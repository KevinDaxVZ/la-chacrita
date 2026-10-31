package pe.lachacrita.support;

/** Distancias en línea recta (haversine). Basta para ordenar chacras de un valle. */
public final class Geo {

    private static final double EARTH_KM = 6371.0;

    private Geo() {
    }

    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * EARTH_KM * Math.asin(Math.sqrt(a));
    }

    /** Redondeo para no revelar la ubicación exacta de la chacra. */
    public static double roundedKm(double km) {
        return km < 10 ? Math.round(km * 10) / 10.0 : Math.round(km);
    }
}
