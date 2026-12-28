package qa.portfolio.service;

public class SlotAlreadyBookedException extends RuntimeException {

    public SlotAlreadyBookedException(String doctorId, String slot) {
        super("Слот " + slot + " у врача " + doctorId + " уже занят");
    }
}
