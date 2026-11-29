package cl.bancocloud.kafkaadmin.service;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.*;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.errors.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import cl.bancocloud.kafkaadmin.api.Requests;
@Service
public class KafkaAdminService {
    private final Admin admin;
    public KafkaAdminService(Admin admin){this.admin=admin;}
    public List<String> topics(){return await(()->admin.listTopics().names().get()).stream().filter(n->n.startsWith("banco.")).sorted().toList();}
    public Map<String,Object> cluster(){var result=admin.describeCluster();return Map.of("clusterId",await(()->result.clusterId().get()),"brokers",await(()->result.nodes().get()).stream().map(n->Map.of("id",n.id(),"host",n.host(),"port",n.port())).toList());}
    public Map<String,Object> describe(String name){
        readable(name);
        var d=await(()->admin.describeTopics(List.of(name)).allTopicNames().get()).get(name);
        var resource=new ConfigResource(ConfigResource.Type.TOPIC,name);
        var config=await(()->admin.describeConfigs(List.of(resource)).all().get()).get(resource);
        var partitions=d.partitions().stream().map(p->Map.of("partition",p.partition(),"leader",p.leader()==null?-1:p.leader().id(),"replicas",p.replicas().stream().map(Node::id).toList(),"isr",p.isr().stream().map(Node::id).toList())).toList();
        var selected=new TreeMap<String,String>();
        for(var key:List.of("retention.ms","cleanup.policy","min.insync.replicas","segment.ms")){var e=config.get(key);if(e!=null)selected.put(key,e.value());}
        return Map.of("name",name,"partitions",partitions,"configs",selected);
    }
    public void create(Requests.Topic request){managed(request.name());
        var topic=new NewTopic(request.name(),request.partitions(),request.replicas()).configs(Map.of("retention.ms",Long.toString(request.retentionMs()),"cleanup.policy",request.cleanupPolicy(),"min.insync.replicas","2"));
        await(()->admin.createTopics(List.of(topic)).all().get());
    }
    public void configure(String name,Requests.Settings settings){managed(name);
        var ops=List.of(new AlterConfigOp(new ConfigEntry("retention.ms",Long.toString(settings.retentionMs())),AlterConfigOp.OpType.SET),new AlterConfigOp(new ConfigEntry("cleanup.policy",settings.cleanupPolicy()),AlterConfigOp.OpType.SET));
        await(()->admin.incrementalAlterConfigs(Map.of(new ConfigResource(ConfigResource.Type.TOPIC,name),ops)).all().get());
    }
    public void partitions(String name,int count){managed(name);await(()->admin.createPartitions(Map.of(name,NewPartitions.increaseTo(count))).all().get());}
    public void delete(String name){managed(name);await(()->admin.deleteTopics(List.of(name)).all().get());}
    public List<String> groups(){return await(()->admin.listConsumerGroups().all().get()).stream().map(ConsumerGroupListing::groupId).filter(n->n.startsWith("banco-")).sorted().toList();}
    public Map<String,Object> group(String id){
        groupName(id);
        var d=await(()->admin.describeConsumerGroups(List.of(id)).all().get()).get(id);
        var offsets=await(()->admin.listConsumerGroupOffsets(id).partitionsToOffsetAndMetadata().get());
        var tracked=new HashSet<TopicPartition>(offsets.keySet());
        d.members().forEach(m->tracked.addAll(m.assignment().topicPartitions()));
        var request=new HashMap<TopicPartition,OffsetSpec>();tracked.forEach(p->request.put(p,OffsetSpec.latest()));
        var ends=request.isEmpty()?Map.<TopicPartition,ListOffsetsResult.ListOffsetsResultInfo>of():await(()->admin.listOffsets(request).all().get());
        var beginnings=new HashMap<TopicPartition,OffsetSpec>();tracked.forEach(p->beginnings.put(p,OffsetSpec.earliest()));
        var starts=beginnings.isEmpty()?Map.<TopicPartition,ListOffsetsResult.ListOffsetsResultInfo>of():await(()->admin.listOffsets(beginnings).all().get());
        var rows=tracked.stream().filter(p->p.topic().startsWith("banco.")).sorted(Comparator.comparing(TopicPartition::topic).thenComparingInt(TopicPartition::partition)).map(p->{
            long end=ends.get(p).offset(),committed=offsets.containsKey(p)?offsets.get(p).offset():-1;
            // -1 indica ausencia de commit; los consumidores del banco comienzan en earliest.
            long effective=committed<0?starts.get(p).offset():committed;
            return Map.of("topic",p.topic(),"partition",p.partition(),"committedOffset",committed,"endOffset",end,"lag",Math.max(0,end-effective));
        }).toList();
        var members=d.members().stream().map(m->Map.of("id",m.consumerId(),"clientId",m.clientId(),"partitions",m.assignment().topicPartitions().stream().map(p->p.topic()+":"+p.partition()).sorted().toList())).toList();
        return Map.of("groupId",id,"state",d.state().toString(),"members",members,"offsets",rows);
    }
    public void resetDemo(String id,String topic){
        groupName(id);managed(topic);
        if(!id.startsWith("banco-demo-"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Solo se reinician grupos banco-demo- sobre topicos administrativos");
        var group=await(()->admin.describeConsumerGroups(List.of(id)).all().get()).get(id);
        if(!group.members().isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Detenga todos los consumidores del grupo antes de reiniciar");
        var d=await(()->admin.describeTopics(List.of(topic)).allTopicNames().get()).get(topic);
        var req=new HashMap<TopicPartition,OffsetSpec>();d.partitions().forEach(p->req.put(new TopicPartition(topic,p.partition()),OffsetSpec.earliest()));
        var offsets=new HashMap<TopicPartition,OffsetAndMetadata>();await(()->admin.listOffsets(req).all().get()).forEach((p,o)->offsets.put(p,new OffsetAndMetadata(o.offset())));
        await(()->admin.alterConsumerGroupOffsets(id,offsets).all().get());
    }
    public static void managed(String name){if(name==null || !name.matches("banco\\.admin\\.[a-z0-9-]{1,60}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use banco.admin. y un sufijo de letras minusculas, numeros o guiones");}
    private void readable(String name){if(name==null || !name.matches("banco\\.[a-zA-Z0-9._-]{1,100}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Topico fuera del banco");}
    private void groupName(String name){if(name==null || !name.matches("banco-[a-zA-Z0-9-]{1,100}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Grupo no valido");}
    @FunctionalInterface interface Call<T>{T call()throws Exception;}
    private <T>T await(Call<T> call){try{return call.call();}catch(Exception ex){
        if(ex instanceof InterruptedException)Thread.currentThread().interrupt();
        Throwable cause=ex instanceof ExecutionException?ex.getCause():ex;
        if(cause instanceof TopicExistsException)throw new ResponseStatusException(HttpStatus.CONFLICT,"El topico ya existe");
        if(cause instanceof UnknownTopicOrPartitionException || cause instanceof GroupIdNotFoundException)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Recurso no encontrado");
        if(cause instanceof InvalidPartitionsException || cause instanceof InvalidConfigurationException || cause instanceof InvalidTopicException)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Configuracion rechazada por Kafka");
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Kafka no pudo completar la operacion",cause);
    }}
}
