package cm.naxa.tv
import androidx.compose.runtime.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.*
import kotlin.random.Random

fun sudokuOptions(grid:List<Int>,index:Int):List<Int>{
 val row=index/9
 val col=index%9
 val used=(0..8).flatMap{n->listOf(row*9+n,n*9+col,(row/3*3+n/3)*9+col/3*3+n%3)}
 return (1..9).filter{value->used.none{it!=index&&grid[it]==value}}
}
fun sudokuCount(grid:List<Int>):Int{
 val blanks=grid.indices.filter{grid[it]==0}
 if(blanks.isEmpty())return if(grid.indices.all{grid[it] in sudokuOptions(grid,it)})1 else 0
 val index=blanks.minBy{sudokuOptions(grid,it).size}
 var count=0
 for(value in sudokuOptions(grid,index)){
  count+=sudokuCount(grid.toMutableList().also{it[index]=value})
  if(count>1)return 2
 }
 return count
}
fun puzzle(seed:Int):List<Int>{
 val random=Random(seed)
 val symbols=(1..9).shuffled(random)
 fun bands()=(0..2).shuffled(random).flatMap{b->(0..2).shuffled(random).map{it+b*3}}
 val rows=bands();val cols=bands()
 val grid=MutableList(81){val row=rows[it/9];symbols[(row*3+row/3+cols[it%9])%9]}
 for(i in grid.indices.shuffled(random).take(32)){
  val previous=grid[i];grid[i]=0
  if(sudokuCount(grid)!=1)grid[i]=previous
 }
 return grid
}
@Composable fun Sudoku(t:(String,String,String)->String){
 var seed by remember{mutableStateOf<Int?>(null)}
 if(seed==null){TextButton(onClick={seed=Random.nextInt()}){Text(t("Sudoku · solo","Sudoku · solo","سودوكو"))};return}
 var initial by remember{mutableStateOf(emptyList<Int>())}
 var grid by remember{mutableStateOf(emptyList<Int>())}
 var selected by remember{mutableIntStateOf(-1)}
 LaunchedEffect(seed){
  val n=seed?:return@LaunchedEffect
  initial=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default){puzzle(n)}
  grid=initial
 }
 if(grid.isEmpty()){LinearProgressIndicator();return}
 val solved=0 !in grid && grid.indices.all{grid[it] in sudokuOptions(grid,it)}
 Text(if(solved)t("Grille résolue","Puzzle solved","تم الحل") else t("Choisissez une case puis un chiffre","Choose a cell then a digit","اختر خانة ثم رقماً"))
 androidx.compose.foundation.layout.Box(Modifier.then(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()))){
 Column{
 repeat(9){r->Row{
 repeat(9){c->
  val i=r*9+c
  val digit=if(grid[i]==0)"·" else grid[i].toString()
  val clash=grid[i]!=0 && grid[i] !in sudokuOptions(grid,i)
  val label=t("Ligne","Row","صف")+" "+(r+1)+" "+t("colonne","column","عمود")+" "+(c+1)+" "+digit
  TextButton(onClick={selected=i},enabled=initial[i]==0 && !solved,modifier=Modifier.size(48.dp).semantics{contentDescription=label;this.selected=i==selected},contentPadding=PaddingValues(0.dp),
   colors=ButtonDefaults.textButtonColors(containerColor=when{selected==i->MaterialTheme.colorScheme.primaryContainer;(r/3+c/3)%2==0->MaterialTheme.colorScheme.surfaceVariant;else->MaterialTheme.colorScheme.surface},disabledContentColor=MaterialTheme.colorScheme.onSurface)){
    Text(if(clash)"!"+digit else digit,color=if(clash)MaterialTheme.colorScheme.error else LocalContentColor.current)
   }
 }
 }}
 }}
 repeat(2){r->Row{repeat(5){c->
 val n=(r*5+c+1)%10
 TextButton(modifier=Modifier.size(48.dp),contentPadding=PaddingValues(0.dp),enabled=selected>=0&&!solved,onClick={grid=grid.toMutableList().also{it[selected]=n}}){Text(if(n==0)"×" else n.toString())}
 }}}
 TextButton(onClick={seed=null}){Text(t("Quitter la grille","Leave puzzle","خروج"))}
}