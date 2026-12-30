import java.io.*;
import java.util.zip.ZipFile;
import java.nio.file.*;
import java.util.*;
import com.example.othello.opponents.catalog.*;
import com.example.othello.game.*;
import com.example.othello.analysis.api.*;
import com.example.othello.analysis.edax.*;
import kotlinx.coroutines.BuildersKt;
import kotlin.coroutines.EmptyCoroutineContext;

class Play {
    public static void main(String[] args) throws Exception {
        var dir=Paths.get(args[0]);
        var items=OpponentPackFormatKt.parseOpponentIndex(Files.readString(dir.resolve("index.json")));
        var asset = new OfficialEvaluationAsset(args[1], "f8b2299612d9fa4414157e70e932636e33111c2602d0c2fc382a7d90ef21b792");
        var engine = new OpponentAiEngine(new ProductionOpponentCandidateProvider());
        var rng = new Random(352);
        int total=0;
        for(var desc: items) {
           try(var zip=new ZipFile(dir.resolve("dist").resolve(desc.getId()+"-v"+desc.getVersion()+".zip").toFile())){
             var pack=OpponentPackFormatKt.parseOpponentManifest(new String(zip.getInputStream(zip.getEntry("manifest.json")).readAllBytes(), "UTF-8"));
             for(var player:pack.getPlayers()) {
               var game=new GameState();
               int count=0; int passes=0;
               for(int i=0;i<130;i++){
                 if(game.getLegalMoves().isEmpty()) {
                   var pass=game.pass();
                   if (!(pass instanceof MoveOutcome.Passed)) break;
                   game=((MoveOutcome.Passed) pass).getState(); passes++;
                   if(passes>2) throw new IllegalStateException();
                   continue;
                 }
                 passes = 0;
                 Position next;
                 if(i%2==0) {
                    var moves=new ArrayList<Position>(game.getLegalMoves());
                    next=moves.get(rng.nextInt(moves.size()));
                 } else {
                    var state=game;
                    OpponentAiMoveResult result=BuildersKt.runBlocking(EmptyCoroutineContext.INSTANCE,
                      (scope, cont)->engine.chooseMove(state,player.getAi(),asset,cont));
                    next=result.getMove();
                    if(!result.getAvailable() || !game.getLegalMoves().contains(next))throw new IllegalStateException(result.toString());
                    count++; total++;
                 }
                 game=((MoveOutcome.Played)game.play(next)).getState();
               }
               if(!(game.getStatus() instanceof GameStatus.Finished) || count==0)throw new IllegalStateException("Did not finish a game");
               System.out.println(pack.getId()+"."+player.getId()+" count="+count+" ply="+game.getPly()+" status="+game.getStatus());
             }
           }
        }
        System.out.println("Verified "+total+" legal Edax replies.");
    }
}
