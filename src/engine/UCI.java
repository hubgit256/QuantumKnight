package engine;
import java.io.*;

public final class UCI {
    private Bitboard board=new Bitboard();
    private Search search;
    private Thread worker;
    private void stop() throws InterruptedException {
        if(worker!=null){search.stop();worker.join();worker=null;}
    }
    private void position(String line){
        String[] parts=line.split(" moves ",2);
        Bitboard next=new Bitboard();
        if(parts[0].startsWith("position fen "))next.loadFEN(parts[0].substring(13));
        else if(!parts[0].equals("position startpos"))throw new IllegalArgumentException("Unknown position");
        if(parts.length>1)for(String move:parts[1].trim().split("\\s+")){
            int selected=0;for(int m:MoveGenerator.generateMoves(next))if(Move.toString(m).equals(move)){selected=m;break;}
            if(selected==0)throw new IllegalArgumentException("Illegal move "+move);
            next.makeMove(selected);
        }
        board=next;
    }
    private void go(String line){
        String[] args=line.split("\\s+");int depth=64;long time=-1,remaining=-1,increment=0;boolean infinite=false;
        for(int i=1;i<args.length;i++){
            String k=args[i];if(k.equals("infinite")){infinite=true;continue;}
            if(i+1>=args.length)break;
            switch(k){
                case "depth" -> depth=Integer.parseInt(args[++i]);
                case "movetime" -> time=Long.parseLong(args[++i]);
                case "wtime","btime" -> {long v=Long.parseLong(args[++i]);if(k.equals(board.whiteToMove?"wtime":"btime"))remaining=v;}
                case "winc","binc" -> {long v=Long.parseLong(args[++i]);if(k.equals(board.whiteToMove?"winc":"binc"))increment=v;}
            }
        }
        if(time<0&&remaining>=0)time=Math.max(1,Math.min(remaining/2,remaining/30+increment/2));
        if(time<0&&depth==64&&!infinite)time=1000;
        final int d=depth;final long t=time;
        search=new Search();
        worker=new Thread(()->{
            Search.Result result=search.find(board,d,t);
            int s=result.score();
            String score=Math.abs(s)>Search.MATE-Search.MAX_PLY?"mate "+((s<0?-1:1)*((Search.MATE-Math.abs(s)+1)/2)):"cp "+s;
            System.out.println("info depth "+result.depth()+" score "+score+" nodes "+result.nodes());
            System.out.println("bestmove "+(result.move()==0?"0000":Move.toString(result.move())));
        });
        worker.start();
    }
    public void run() throws Exception{
        BufferedReader in=new BufferedReader(new InputStreamReader(System.in));String line;
        while((line=in.readLine())!=null){
            line=line.trim();
            try {
                if(line.equals("uci")){System.out.println("id name QuantumKnight\nid author Sanjay Kumar\nuciok");}
                else if(line.equals("isready"))System.out.println("readyok");
                else if(line.equals("stop"))stop();
                else if(line.equals("quit")){stop();return;}
                else if(line.equals("ucinewgame")){stop();board=new Bitboard();}
                else if(line.startsWith("position ")){stop();position(line);}
                else if(line.equals("go")||line.startsWith("go ")){stop();go(line);}
            }catch(RuntimeException ex){System.out.println("info string "+ex.getMessage());}
        }
        stop();
    }
}
