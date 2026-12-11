package engine;
public class Perft {
    public static long count(Bitboard b,int d) {
        if(d==0)return 1;
        int[] moves=MoveGenerator.generateMoves(b);
        if(d==1)return moves.length;
        long n=0;
        for(int m:moves){b.makeMove(m);n+=count(b,d-1);b.unmakeMove(m);}
        return n;
    }
    public static void main(String[] args){
        String[] fens={Bitboard.START_FEN,"r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1","8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1"};
        long[][] expected={{20,400,8902,197281},{48,2039,97862,4085603},{14,191,2812,43238}};
        Bitboard b=new Bitboard();
        for(int i=0;i<fens.length;i++){
            b.loadFEN(fens[i]);
            for(int d=1;d<=4;d++){
                long n=count(b,d);
                System.out.printf("Position %d depth %d: %d expected %d%n",i+1,d,n,expected[i][d-1]);
                if(n!=expected[i][d-1])throw new AssertionError("perft mismatch");
            }
        }
    }
}
