package cl.ufro.isoft.rickmorty.exception;

public class LocationNotFoundException extends RuntimeException {

    public LocationNotFoundException(int id) {
        super("Ubicaci\u00F3n '" + id + "' no encontrada");
    }
}
