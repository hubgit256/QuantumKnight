package engine;

import java.util.SplittableRandom;

/** Iterative deepening negamax, alpha-beta, quiescence and a fixed-size TT. */
public final class Search {
    static final int MATE=30000, INF=32000, MAX_PLY=100, MASK=(1<<18)-1;
    private static final long[][] KEYS=new long[13][64];
    private static final long[] STATE=new long[160];
    static {
        SplittableRandom rng=new SplittableRandom(20260705);
        for(long[] a:KEYS)for(int i=0;i<a.length;i++)a[i]=rng.nextLong();
        for(int i=0;i<STATE.length;i++)STATE[i]=rng.nextLong();
    }
    private final long[] keys=new long[MASK+1];
    private final int[] scores=new int[MASK+1], moves=new int[MASK+1], depths=new int[MASK+1], flags=new int[MASK+1];
    private final int[][] killers=new int[MAX_PLY][2];
    private final int[][] history=new int[13][64];
    private final long[] path=new long[MAX_PLY];
    private long deadline,nodes;
    private volatile boolean stopped;
    private static final class Halt extends RuntimeException {}
    public record Result(int move,int score,int depth,long nodes){}
    public void stop(){stopped=true;}
    public static long hash(Bitboard b){
        long h=STATE[b.castlingRights]^STATE[16+b.enPassant+1]^(b.whiteToMove?STATE[82]:0);
        for(int p=1;p<=12;p++){long bb=b.pieces(p);while(bb!=0){int sq=Long.numberOfTrailingZeros(bb);h^=KEYS[p][sq];bb&=bb-1;}}
        return h;
    }
    private void tick(){if((++nodes&511)==0&&(stopped||System.nanoTime()>=deadline))throw new Halt();}
    public Result find(Bitboard b,int maxDepth,long millis){
        deadline=millis>0?System.nanoTime()+millis*1_000_000L:Long.MAX_VALUE;
        nodes=0;
        int[] legal=MoveGenerator.generateMoves(b);
        if(legal.length==0)return new Result(0,MoveGenerator.inCheck(b,b.whiteToMove)?-MATE:0,0,0);
        Result best=new Result(legal[0],0,0,0);
        for(int depth=1;depth<=Math.min(maxDepth,MAX_PLY-2);depth++){
            try{
                if(stopped||System.nanoTime()>=deadline)break;
                int score=negamax(b,depth,-INF,INF,0);
                int move=moves[(int)hash(b)&MASK];
                if(move!=0)best=new Result(move,score,depth,nodes);
                if(Math.abs(score)>MATE-MAX_PLY)break;
            }catch(Halt e){break;}
        }
        return new Result(best.move,best.score,best.depth,nodes);
    }
    private boolean drawn(Bitboard b,long h,int ply){
        if(b.halfmove>=100)return true;
        for(int i=ply-2;i>=0&&i>=ply-b.halfmove;i-=2)if(path[i]==h)return true;
        return false;
    }
    private int negamax(Bitboard b,int depth,int alpha,int beta,int ply){
        tick();
        if(ply>=MAX_PLY-1)return Evaluation.evaluate(b);
        if(depth<=0)return quiet(b,alpha,beta,ply);
        long h=hash(b);if(ply>0&&drawn(b,h,ply))return 0;path[ply]=h;
        int slot=(int)h&MASK, ttMove=keys[slot]==h?moves[slot]:0;
        int orig=alpha;
        if(ply>0&&ttMove!=0&&depths[slot]>=depth&&b.halfmove<80){
            int s=fromTT(scores[slot],ply);
            if(flags[slot]==0||(flags[slot]==1&&s>=beta)||(flags[slot]==2&&s<=alpha))return s;
        }
        boolean check=MoveGenerator.inCheck(b,b.whiteToMove);
        int[] list=MoveGenerator.generateMoves(b);
        if(list.length==0)return check?-MATE+ply:0;
        order(list,ttMove,ply);
        int best=-INF,bestMove=list[0],number=0;
        for(int m:list){
            boolean tactical=Move.getCaptured(m)!=0||Move.getType(m)==Move.PROMOTION;
            b.makeMove(m);
            int s;
            try{
                if(number==0)s=-negamax(b,depth-1,-beta,-alpha,ply+1);
                else {
                    int reduction=depth>=3&&number>=4&&!tactical&&!check&&!MoveGenerator.inCheck(b,b.whiteToMove)?1:0;
                    s=-negamax(b,depth-1-reduction,-alpha-1,-alpha,ply+1);
                    if(reduction>0&&s>alpha)s=-negamax(b,depth-1,-alpha-1,-alpha,ply+1);
                    if(s>alpha&&s<beta)s=-negamax(b,depth-1,-beta,-alpha,ply+1);
                }
            }finally{b.unmakeMove(m);}
            number++;
            if(s>best){best=s;bestMove=m;}
            if(s>alpha)alpha=s;
            if(alpha>=beta){
                if(!tactical){if(killers[ply][0]!=m){killers[ply][1]=killers[ply][0];killers[ply][0]=m;}
                    int p=Move.getPiece(m),to=Move.getTo(m);history[p][to]=Math.min(20000,history[p][to]+depth*depth);}
                break;
            }
        }
        keys[slot]=h;moves[slot]=bestMove;depths[slot]=depth;scores[slot]=toTT(best,ply);flags[slot]=best<=orig?2:best>=beta?1:0;
        return best;
    }
    private int quiet(Bitboard b,int alpha,int beta,int ply){
        tick();if(ply>=MAX_PLY-1)return Evaluation.evaluate(b);
        long h=hash(b);if(drawn(b,h,ply))return 0;path[ply]=h;
        boolean check=MoveGenerator.inCheck(b,b.whiteToMove);
        int[] list=MoveGenerator.generateMoves(b);
        if(list.length==0)return check?-MATE+ply:0;
        if(!check){int stand=Evaluation.evaluate(b);if(stand>=beta)return stand;alpha=Math.max(alpha,stand);}
        order(list,0,ply);
        for(int m:list){
            if(!check&&Move.getCaptured(m)==0&&Move.getType(m)!=Move.PROMOTION)continue;
            b.makeMove(m);int s;
            try{s=-quiet(b,-beta,-alpha,ply+1);}finally{b.unmakeMove(m);}
            if(s>=beta)return s;alpha=Math.max(alpha,s);
        }
        return alpha;
    }
    private void order(int[] a,int tt,int ply){
        int[] s=new int[a.length];
        for(int i=0;i<a.length;i++){
            int m=a[i],p=Move.getPiece(m),c=Move.getCaptured(m);
            s[i]=m==tt?1_000_000:c!=0?100_000+16*value(c)-value(p):m==killers[ply][0]?90_000:m==killers[ply][1]?80_000:history[p][Move.getTo(m)];
            if(Move.getType(m)==Move.PROMOTION)s[i]+=200_000+value(Move.getPromotion(m));
        }
        for(int i=1;i<a.length;i++){int m=a[i],v=s[i],j=i;while(j>0&&s[j-1]<v){a[j]=a[j-1];s[j]=s[j-1];j--;}a[j]=m;s[j]=v;}
    }
    private static int value(int p){return Evaluation.VALUE[(p-1)%6+1];}
    private static int toTT(int s,int ply){return s>MATE-MAX_PLY?s+ply:s<-MATE+MAX_PLY?s-ply:s;}
    private static int fromTT(int s,int ply){return s>MATE-MAX_PLY?s-ply:s<-MATE+MAX_PLY?s+ply:s;}
}
