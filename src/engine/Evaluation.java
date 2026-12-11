package engine;

/** Handcrafted tapered evaluation, in centipawns, relative to side to move. */
public final class Evaluation {
    static final int[] VALUE={0,100,320,335,500,950,0};
    private static final int[] PHASE={0,0,1,1,2,4,0};
    public static int evaluate(Bitboard b) {
        int mg=0,eg=0,phase=0;
        for(int p=1;p<=12;p++){
            boolean w=p<=6; int t=(p-1)%6+1, sign=w?1:-1;
            long bb=b.pieces(p);
            int count=Long.bitCount(bb);
            phase+=count*PHASE[t];
            mg+=sign*count*VALUE[t]; eg+=sign*count*VALUE[t];
            if(t==3 && count>=2){mg+=sign*30;eg+=sign*45;}
            while(bb!=0){
                int sq=Long.numberOfTrailingZeros(bb);bb&=bb-1;
                int f=sq%8,r=w?sq/8:7-sq/8;
                int center=14-Math.abs(2*f-7)-Math.abs(2*r-7);
                int m=0,e=0;
                switch(t){
                    case 1 -> {
                        m=5*r+center; e=10*r;
                        long own=b.pieces(w?1:7),opp=b.pieces(w?7:1);
                        long file=0x0101010101010101L<<f;
                        long adjacent=(f>0?file>>>1:0)|(f<7?file<<1:0);
                        if(Long.bitCount(own&file)>1){m-=12;e-=18;}
                        if((own&adjacent)==0){m-=15;e-=12;}
                        long ahead=w?(-1L<<((sq/8+1)*8)):((1L<<(sq/8*8))-1);
                        if((opp&ahead&(file|adjacent))==0){m+=r*r*2;e+=r*r*5;}
                    }
                    case 2 -> {m=7*center-35;e=4*center-20;}
                    case 3 -> {m=3*center-10;e=3*center-10;}
                    case 4 -> {long file=0x0101010101010101L<<f; m=(b.pieces(w?1:7)&file)==0?15:0;e=2*center;if(r==6)m+=20;}
                    case 5 -> {m=center;e=3*center;}
                    case 6 -> {m=-5*center-8*r+(r==0&&(f==6||f==2)?30:0);e=6*center-30;}
                }
                if(t>=2&&t<=5){
                    long attacks=switch(t){case 2->AttackTables.knightAttacks(sq);case 3->AttackTables.bishopAttacks(sq,b.allPieces);case 4->AttackTables.rookAttacks(sq,b.allPieces);default->AttackTables.queenAttacks(sq,b.allPieces);};
                    int mobility=Long.bitCount(attacks&~(w?b.whitePieces:b.blackPieces));
                    m+=mobility*(t==5?1:3); e+=mobility*2;
                }
                mg+=sign*m;eg+=sign*e;
            }
        }
        phase=Math.min(24,phase);
        int score=(mg*phase+eg*(24-phase))/24;
        return (b.whiteToMove?score:-score)+10;
    }
}
