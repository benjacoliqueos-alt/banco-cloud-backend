package cl.bancocloud.mensajeria.config;

public final class ResourceNames {
    private ResourceNames() { }
    public static final String PREFIX="banco.admin.";
    public static final String PATTERN="banco\\.admin\\.[A-Za-z0-9][A-Za-z0-9._-]{0,79}";
    public static final String ROUTING_KEY="[A-Za-z0-9._*#-]{0,128}";
    public static void requireManaged(String name) {
        if(name==null || !name.matches(PATTERN))
            throw new IllegalArgumentException("Nombre requerido: banco.admin. seguido de 1 a 80 letras, numeros, puntos, guiones o guiones bajos");
    }
}
