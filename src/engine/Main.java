package engine;
public class Main {
    public static void main(String[] args) throws Exception {
        if(args.length>0 && args[0].equals("perft")) Perft.main(args);
        else new UCI().run();
    }
}
