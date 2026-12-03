package utility;

public class Helper {
    // Kiszűr mindent speciális karaktereket vezető-és záró szóközt
    // Az egyetlen kivétel a kötőjel (-)
    public static String filterString(String inputString){
        return inputString
                .replaceAll("[^\\p{L}\\s'-]", "")
                .replaceAll("\\s+", " ")
                .strip();
    }
}
