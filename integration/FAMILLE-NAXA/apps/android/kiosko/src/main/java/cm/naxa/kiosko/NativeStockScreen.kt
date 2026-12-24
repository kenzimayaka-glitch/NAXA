package cm.naxa.kiosko
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

@Composable internal fun NativeStockScreen(
 canWrite:Boolean,
 load:suspend ()->Pair<NativeBusinessRecords,NativeBusinessRecords>,
 post:suspend (NativeStockCommand)->NativeStockReadback,
 onBack:()->Unit
){
 var source by remember{mutableStateOf<Pair<NativeBusinessRecords,NativeBusinessRecords>?>(null)}
 var product by remember{mutableStateOf<Map<String,String>?>(null)}
 var supplier by remember{mutableStateOf<String?>(null)}
 var kind by remember{mutableStateOf("receive")}
 var qty by remember{mutableStateOf("")}
 var unit by remember{mutableStateOf("")}
 var status by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)}
 var pending by remember{mutableStateOf<NativeStockCommand?>(null)}
 var refresh by remember{mutableStateOf(0)}
 val scope=rememberCoroutineScope()
 LaunchedEffect(canWrite,refresh){source=null;if(canWrite){try{source=load()}catch(e:CancellationException){throw e}catch(e:Exception){status="Catalogue indisponible"}}}
 BackHandler(busy||pending!=null){}
 val editable=canWrite&&!busy&&pending==null
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Button(enabled=!busy&&pending==null,onClick=onBack){Text("Retour au catalogue")}
  Text("Mouvement de stock",style=MaterialTheme.typography.headlineSmall)
  if(!canWrite){Text("Ce compte ne peut pas modifier le stock.")}
  else {
   if(source==null&&editable) OutlinedButton(onClick={refresh++}){Text("Recharger le catalogue")}
   val current=source
   if(current!=null){
    Text("Choisir un produit")
    current.first.rows.forEach{row->
     if(row["product_id"]!=null&&row["version"]?.toLongOrNull()!=null&&row["stock"]?.toLongOrNull()!=null)
      OutlinedButton(enabled=editable,onClick={product=row}){Text((if(product==row)"✓ " else "")+row["name"].orEmpty()+" · Stock "+row["stock"])}
    }
    if(current.first.truncated)Text("Les 100 premiers produits sont affichés.")
    if(product!=null||pending!=null){
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
      FilterChip(selected=kind=="receive",enabled=editable,onClick={kind="receive"},label={Text("Réception")})
      FilterChip(selected=kind=="sale",enabled=editable,onClick={kind="sale";supplier=null},label={Text("Sortie pour vente")})
     }
     if(kind=="receive"){
      Text("Choisir un fournisseur")
      current.second.rows.forEach{row->row["supplier_id"]?.let{id->
       OutlinedButton(enabled=editable,onClick={supplier=id}){Text((if(supplier==id)"✓ " else "")+row["name"].orEmpty())}
      }}
     }
     OutlinedTextField(value=qty,onValueChange={if(it.length<=7&&it.all{c->c in '0'..'9'})qty=it},enabled=editable,label={Text("Quantité")})
     OutlinedTextField(value=unit,onValueChange={if(it.length<=16&&it.all{c->c in '0'..'9'})unit=it},enabled=editable,label={Text("Montant unitaire FCFA")})
     Button(enabled=canWrite&&!busy,onClick={
      if(busy)return@Button
      val row=product
      val command=pending?:NativeStockCommand(UUID.randomUUID().toString(),row?.get("product_id").orEmpty(),kind,if(kind=="receive")supplier else null,qty.toLongOrNull()?:0,unit.toLongOrNull()?:-1,row?.get("version")?.toLongOrNull()?:-1,row?.get("stock")?.toLongOrNull()?:-1)
      if(!command.valid()){status="Vérifiez la quantité, le montant et le fournisseur.";return@Button}
      pending=command
      busy=true
      status="Vérification du stock…"
      scope.launch{
       try{
        val reread=post(command)
        check(NativeStockPolicy.rereadConfirmed(command,reread))
        status="Mouvement confirmé · Stock : "+reread.stock
        pending=null;product=null;supplier=null;qty="";unit="";refresh++
       }catch(e:CancellationException){throw e}catch(e:Exception){status="Mouvement non confirmé. Reprenez la même demande."}finally{busy=false}
      }
     }){Text(if(pending!=null)"Reprendre la même demande" else "Enregistrer le mouvement")}
    }
   }
  }
  Text(status)
 }
}
