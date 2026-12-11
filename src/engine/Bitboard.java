package engine;

public class Bitboard {
    // ===== PIECE BITBOARDS =====
    long whitePawns, whiteKnights, whiteBishops, whiteRooks, whiteQueens, whiteKing;
    long blackPawns, blackKnights, blackBishops, blackRooks, blackQueens, blackKing;
    long whitePieces, blackPieces, allPieces, emptySquares;
    
    // ===== GAME STATE =====
    boolean whiteToMove = true;
    int castlingRights = 15, enPassant = -1, halfmove = 0, fullmove = 1;
    private final int[] state = new int[2048];
    private int ply;
    public static final String START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    
    // ===== CONSTANTS =====
    public static final int EMPTY = 0;
    public static final int WHITE_PAWN = 1;
    public static final int WHITE_KNIGHT = 2;
    public static final int WHITE_BISHOP = 3;
    public static final int WHITE_ROOK = 4;
    public static final int WHITE_QUEEN = 5;
    public static final int WHITE_KING = 6;
    public static final int BLACK_PAWN = 7;
    public static final int BLACK_KNIGHT = 8;
    public static final int BLACK_BISHOP = 9;
    public static final int BLACK_ROOK = 10;
    public static final int BLACK_QUEEN = 11;
    public static final int BLACK_KING = 12;
    
    // ===== CONSTRUCTOR =====
    public Bitboard() {
        setupStartPosition();
    }
    
    // ===== SETUP =====
    public void setupStartPosition() {
        whitePawns   = 0xFF00L;
        whiteKnights = (1L << 1) | (1L << 6);
        whiteBishops = (1L << 2) | (1L << 5);
        whiteRooks   = (1L << 0) | (1L << 7);
        whiteQueens  = (1L << 3);
        whiteKing    = (1L << 4);
        
        blackPawns   = 0xFF000000000000L;
        blackKnights = (1L << 57) | (1L << 62);
        blackBishops = (1L << 58) | (1L << 61);
        blackRooks   = (1L << 56) | (1L << 63);
        blackQueens  = (1L << 59);
        blackKing    = (1L << 60);
        
        whiteToMove = true; castlingRights = 15; enPassant = -1; halfmove = 0; fullmove = 1; ply = 0;
        updateAll();
    }
    
    // ===== UPDATE COMBINED BITBOARDS =====
    public void updateAll() {
        whitePieces = whitePawns | whiteKnights | whiteBishops | whiteRooks | whiteQueens | whiteKing;
        blackPieces = blackPawns | blackKnights | blackBishops | blackRooks | blackQueens | blackKing;
        allPieces = whitePieces | blackPieces;
        emptySquares = ~allPieces;
    }
    
    public long pieces(int piece) {
        return switch(piece) {
            case 1 -> whitePawns;
            case 2 -> whiteKnights;
            case 3 -> whiteBishops;
            case 4 -> whiteRooks;
            case 5 -> whiteQueens;
            case 6 -> whiteKing;
            case 7 -> blackPawns;
            case 8 -> blackKnights;
            case 9 -> blackBishops;
            case 10 -> blackRooks;
            case 11 -> blackQueens;
            case 12 -> blackKing;
            default -> 0;
        };
    }

    private void xor(int piece, long mask) {
        switch(piece) {
            case 1: whitePawns ^= mask; break;
            case 2: whiteKnights ^= mask; break;
            case 3: whiteBishops ^= mask; break;
            case 4: whiteRooks ^= mask; break;
            case 5: whiteQueens ^= mask; break;
            case 6: whiteKing ^= mask; break;
            case 7: blackPawns ^= mask; break;
            case 8: blackKnights ^= mask; break;
            case 9: blackBishops ^= mask; break;
            case 10: blackRooks ^= mask; break;
            case 11: blackQueens ^= mask; break;
            case 12: blackKing ^= mask; break;
        }
    }

    public void loadFEN(String fen) {
        String[] fields = fen.trim().split("\\s+");
        for (int p = 1; p <= 12; p++) xor(p, pieces(p));
        int sq = 56;
        for (char c : fields[0].toCharArray()) {
            if (c == '/') sq -= 16;
            else if (Character.isDigit(c)) sq += c - '0';
            else {
                int p = " PNBRQKpnbrqk".indexOf(c);
                if (p < 1 || sq < 0 || sq >= 64) throw new IllegalArgumentException("Invalid FEN");
                xor(p, 1L << sq++);
            }
        }
        whiteToMove = fields[1].equals("w");
        castlingRights = 0;
        for (int i=0;i<4;i++) if(fields[2].indexOf("KQkq".charAt(i))>=0) castlingRights |= 1<<i;
        enPassant = fields[3].equals("-") ? -1 : (fields[3].charAt(0)-'a') + 8*(fields[3].charAt(1)-'1');
        halfmove = fields.length>4 ? Integer.parseInt(fields[4]) : 0;
        fullmove = fields.length>5 ? Integer.parseInt(fields[5]) : 1;
        ply = 0;
        updateAll();
    }

    private static int rookRight(int sq) {
        return switch(sq) { case 0 -> 2; case 7 -> 1; case 56 -> 8; case 63 -> 4; default -> 0; };
    }

    // Reversible XOR updates; the state stack stores non-piece information.
    public void makeMove(int move) {
        int from=Move.getFrom(move), to=Move.getTo(move), p=Move.getPiece(move), c=Move.getCaptured(move);
        int type=Move.getType(move);
        state[ply++]=castlingRights | ((enPassant+1)<<4) | (halfmove<<11);
        togglePieces(move);
        if(p==WHITE_KING) castlingRights &= ~3;
        if(p==BLACK_KING) castlingRights &= ~12;
        if(p==WHITE_ROOK || p==BLACK_ROOK) castlingRights &= ~rookRight(from);
        if(c==WHITE_ROOK || c==BLACK_ROOK) castlingRights &= ~rookRight(to);
        boolean pawn=p==WHITE_PAWN || p==BLACK_PAWN;
        enPassant=pawn && Math.abs(to-from)==16 ? (from+to)/2 : -1;
        halfmove=pawn || c!=0 ? 0 : halfmove+1;
        if(!whiteToMove) fullmove++;
        whiteToMove=!whiteToMove;
        updateAll();
    }

    private void togglePieces(int move) {
        int from=Move.getFrom(move), to=Move.getTo(move), p=Move.getPiece(move), c=Move.getCaptured(move);
        int type=Move.getType(move);
        if(type==Move.PROMOTION) {
            xor(p,1L<<from); xor(Move.getPromotion(move),1L<<to);
        } else xor(p,(1L<<from)|(1L<<to));
        if(c!=0) xor(c,1L<<(type==Move.EN_PASSANT ? to+(p==WHITE_PAWN?-8:8) : to));
        if(type==Move.CASTLE) {
            int rf=to>from ? from+3 : from-4, rt=to>from ? from+1 : from-1;
            xor(p==WHITE_KING?WHITE_ROOK:BLACK_ROOK,(1L<<rf)|(1L<<rt));
        }
    }

    public void unmakeMove(int move) {
        togglePieces(move);
        whiteToMove=!whiteToMove;
        if(!whiteToMove) fullmove--;
        int old=state[--ply];
        castlingRights=old&15; enPassant=((old>>>4)&127)-1; halfmove=old>>>11;
        updateAll();
    }

    // ===== DISPLAY =====
    public char getPiece(int square) {
        long mask = 1L << square;
        if ((whitePawns & mask) != 0) return 'P';
        if ((whiteKnights & mask) != 0) return 'N';
        if ((whiteBishops & mask) != 0) return 'B';
        if ((whiteRooks & mask) != 0) return 'R';
        if ((whiteQueens & mask) != 0) return 'Q';
        if ((whiteKing & mask) != 0) return 'K';
        if ((blackPawns & mask) != 0) return 'p';
        if ((blackKnights & mask) != 0) return 'n';
        if ((blackBishops & mask) != 0) return 'b';
        if ((blackRooks & mask) != 0) return 'r';
        if ((blackQueens & mask) != 0) return 'q';
        if ((blackKing & mask) != 0) return 'k';
        return '.';
    }
    
    public void printBoard() {
        System.out.println("\n  +-----------------+");
        for (int rank = 7; rank >= 0; rank--) {
            System.out.print((rank + 1) + " | ");
            for (int file = 0; file < 8; file++) {
                System.out.print(getPiece(rank * 8 + file) + " ");
            }
            System.out.println("| " + (rank + 1));
        }
        System.out.println("  +-----------------+");
        System.out.println("    a b c d e f g h");
        System.out.println("White to move: " + whiteToMove);
    }
}
