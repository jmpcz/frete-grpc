package br.ufg.sd.gateway;

public final class RequestIdHolder {

    private static final ThreadLocal<String> ID = new ThreadLocal<>();

    public static void set(String id) {
        ID.set(id);
    }

    public static String get() {
        return ID.get();
    }

    public static void clear() {
        ID.remove();
    }

    private RequestIdHolder() {
    }
}
