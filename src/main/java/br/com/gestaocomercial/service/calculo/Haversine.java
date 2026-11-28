package br.com.gestaocomercial.service.calculo;

/**
 * Distância em linha reta entre dois pontos da superfície terrestre
 * (fórmula de Haversine, considerando a Terra uma esfera de raio médio 6.371 km).
 * <p>
 * É uma aproximação: a distância real por ruas é maior. Para cobrar entrega,
 * a empresa compensa isso no valor por km.
 * </p>
 */
public final class Haversine {

    /** Raio médio da Terra em quilômetros. */
    public static final double RAIO_TERRA_KM = 6371.0;

    private Haversine() {
    }

    /**
     * Retorna distância em quilômetros.
     *
     * @param lat1 latitude do ponto 1, em graus
     * @param lon1 longitude do ponto 1, em graus
     * @param lat2 latitude do ponto 2, em graus
     * @param lon2 longitude do ponto 2, em graus
     * @return distância em quilômetros
     */
    public static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * RAIO_TERRA_KM * Math.asin(Math.sqrt(a));
    }
}
