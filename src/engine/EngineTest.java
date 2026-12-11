package engine;

public final class EngineTest {
    private static void require(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    private static int move(Bitboard b,String notation){
        for(int m:MoveGenerator.generateMoves(b))if(Move.toString(m).equals(notation))return m;
        throw new AssertionError("Missing "+notation);
    }
    public static void main(String[] args){
        Perft.main(args);
        Bitboard b=new Bitboard();
        String[] fens={Bitboard.START_FEN,"r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 8 20","4k3/P7/8/3pP3/8/8/8/4K3 w - d6 0 1"};
        for(String fen:fens){
            b.loadFEN(fen);
            long hash=Search.hash(b);int hm=b.halfmove,fm=b.fullmove;
            for(int m:MoveGenerator.generateMoves(b)){
                b.makeMove(m);b.unmakeMove(m);
                require(Search.hash(b)==hash&&b.halfmove==hm&&b.fullmove==fm,"Undo "+Move.toString(m));
            }
        }
        int ep=move(b,"e5d6");b.makeMove(ep);
        require(b.getPiece(43)=='P'&&b.getPiece(35)=='.',"En passant");
        b.unmakeMove(ep);
        int promotion=move(b,"a7a8q");b.makeMove(promotion);
        require(b.getPiece(56)=='Q'&&b.getPiece(48)=='.',"Promotion");
        b.unmakeMove(promotion);
        b.loadFEN("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1");
        Search.Result r=new Search().find(b,3,0);
        b.makeMove(r.move());
        require(MoveGenerator.generateMoves(b).length==0&&MoveGenerator.inCheck(b,b.whiteToMove),"Mate in one");
        b.unmakeMove(r.move());
        b.loadFEN("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1");
        r=new Search().find(b,3,0);
        require(r.move()==0&&r.score()==0,"Stalemate");
        b.setupStartPosition();long before=Search.hash(b);
        r=new Search().find(b,64,50);
        require(Search.hash(b)==before&&r.move()!=0,"Timed search restores board");
        System.out.println("All engine regression tests passed.");
    }
}
