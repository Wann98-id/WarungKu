package com.warungku

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Category(val id:String,val name:String)
data class Product(val id:String,val name:String,val categoryId:String,val unit:String,val cost:Long,val price:Long,val image:String="")
data class Sale(val id:String,val productName:String,val qty:Int,val cost:Long,val price:Long,val createdAt:Long) {
    val total get() = qty * price
    val profit get() = qty * (price-cost)
}
data class StoreData(val categories:List<Category>,val products:List<Product>,val sales:List<Sale>,val dark:Boolean)

class MainActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent { WarungKuApp() }}
}
private fun money(v:Long)=NumberFormat.getCurrencyInstance(Locale("id","ID")).format(v)
private fun day(ts:Long)=SimpleDateFormat("dd/MM/yyyy",Locale("id","ID")).format(Date(ts))
private fun encode(d:StoreData):String {
    val root=JSONObject().put("dark",d.dark)
    root.put("categories",JSONArray().apply { d.categories.forEach { put(JSONObject().put("id",it.id).put("name",it.name)) } })
    root.put("products",JSONArray().apply { d.products.forEach { put(JSONObject().put("id",it.id).put("name",it.name).put("categoryId",it.categoryId).put("unit",it.unit).put("cost",it.cost).put("price",it.price).put("image",it.image)) } })
    root.put("sales",JSONArray().apply { d.sales.forEach { put(JSONObject().put("id",it.id).put("productName",it.productName).put("qty",it.qty).put("cost",it.cost).put("price",it.price).put("createdAt",it.createdAt)) } })
    return root.toString(2)
}
private fun decode(raw:String):StoreData {
    val j=JSONObject(raw);val cats=mutableListOf<Category>();val ps=mutableListOf<Product>();val ss=mutableListOf<Sale>()
    val ca=j.optJSONArray("categories")?:JSONArray()
    for(i in 0 until ca.length()){val x=ca.getJSONObject(i);cats.add(Category(x.getString("id"),x.getString("name")))}
    val pa=j.optJSONArray("products")?:JSONArray()
    for(i in 0 until pa.length()){val x=pa.getJSONObject(i);ps.add(Product(x.getString("id"),x.getString("name"),x.optString("categoryId"),x.optString("unit","pcs"),x.optLong("cost"),x.optLong("price"),x.optString("image")))}
    val sa=j.optJSONArray("sales")?:JSONArray()
    for(i in 0 until sa.length()){val x=sa.getJSONObject(i);ss.add(Sale(x.getString("id"),x.getString("productName"),x.getInt("qty"),x.getLong("cost"),x.getLong("price"),x.getLong("createdAt")))}
    require(cats.isNotEmpty())
    return StoreData(cats,ps,ss,j.optBoolean("dark"))
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun WarungKuApp(){
    val context=androidx.compose.ui.platform.LocalContext.current
    val prefs=remember{context.getSharedPreferences("warungku",0)}
    var dark by remember{mutableStateOf(prefs.getBoolean("dark",false))}
    val categories=remember{mutableStateListOf(Category("general","Umum"))}
    val products=remember{mutableStateListOf<Product>()}
    val sales=remember{mutableStateListOf<Sale>()}
    var ready by remember{mutableStateOf(false)}
    var tab by remember{mutableIntStateOf(0)}
    var message by remember{mutableStateOf<String?>(null)}
    var editing by remember{mutableStateOf<Product?>(null)}
    var productDialog by remember{mutableStateOf(false)}
    var categoryDialog by remember{mutableStateOf(false)}
    var imageUri by remember{mutableStateOf("")}
    fun snapshot()=StoreData(categories.toList(),products.toList(),sales.toList(),dark)
    fun save(){prefs.edit().putString("data",encode(snapshot())).putBoolean("dark",dark).apply()}
    fun restore(d:StoreData){categories.clear();categories.addAll(d.categories);products.clear();products.addAll(d.products);sales.clear();sales.addAll(d.sales);dark=d.dark;save()}
    LaunchedEffect(Unit){prefs.getString("data",null)?.let{raw->runCatching{decode(raw)}.onSuccess{categories.clear();categories.addAll(it.categories);products.addAll(it.products);sales.addAll(it.sales);dark=it.dark}};ready=true}
    val pickImage=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u:Uri?->if(u!=null){runCatching{context.contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION)};imageUri=u.toString()}}
    val backup=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){u->if(u!=null)runCatching{context.contentResolver.openOutputStream(u)?.use{it.write(encode(snapshot()).toByteArray())};message="Backup berhasil disimpan"}.onFailure{message="Backup gagal: " + it.message}}
    val restoreFile=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u->if(u!=null)runCatching{context.contentResolver.openInputStream(u)!!.bufferedReader().use{decode(it.readText())}}.onSuccess{restore(it);message="Backup berhasil dipulihkan"}.onFailure{message="File backup tidak valid"}}
    MaterialTheme(colorScheme=if(dark)darkColorScheme(primary=androidx.compose.ui.graphics.Color(0xFF69D5BD)) else lightColorScheme(primary=androidx.compose.ui.graphics.Color(0xFF087E70))){
        Scaffold(topBar={TopAppBar(title={Text("WarungKu",fontWeight=FontWeight.Bold)},actions={
            IconButton(onClick={dark=!dark;save()}){Icon(if(dark)Icons.Default.LightMode else Icons.Default.DarkMode,"Tema")}
            IconButton(onClick={backup.launch("WarungKu-backup.json")}){Icon(Icons.Default.Download,"Backup")}
            IconButton(onClick={restoreFile.launch(arrayOf("application/json","text/*"))}){Icon(Icons.Default.UploadFile,"Restore")}
        })},bottomBar={NavigationBar{val labels=listOf("Ringkasan","Barang","Penjualan","Laporan","Kategori");val icons=listOf(Icons.Default.Dashboard,Icons.Default.Inventory2,Icons.Default.PointOfSale,Icons.Default.Assessment,Icons.Default.Category);labels.forEachIndexed{i,s->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Icon(icons[i],null)},label={Text(s)})}}}){pad->
            if(!ready)Box(Modifier.fillMaxSize().padding(pad),contentAlignment=Alignment.Center){CircularProgressIndicator()}
            else when(tab){
                0->Dashboard(Modifier.padding(pad),products,sales)
                1->ProductScreen(Modifier.padding(pad),products,categories,{editing=null;imageUri="";productDialog=true},{editing=it;imageUri=it.image;productDialog=true},{products.remove(it);save()})
                2->SalesScreen(Modifier.padding(pad),products,sales){p,q,pr->sales.add(Sale(UUID.randomUUID().toString(),p.name,q,p.cost,pr,System.currentTimeMillis()));save();message="Penjualan tersimpan"}
                3->ReportScreen(Modifier.padding(pad),sales)
                else->CategoryScreen(Modifier.padding(pad),categories,products,{categoryDialog=true}){c->
                    val g=categories.firstOrNull{it.name=="Umum"}?:Category(UUID.randomUUID().toString(),"Umum").also{categories.add(it)}
                    products.indices.forEach{i->if(products[i].categoryId==c.id)products[i]=products[i].copy(categoryId=g.id)}
                    categories.remove(c);save()
                }
            }
        }
        if(productDialog)ProductDialog(editing,categories,imageUri,{pickImage.launch(arrayOf("image/*"))},{productDialog=false}){p->
            if(editing==null)products.add(p) else {val i=products.indexOfFirst{it.id==p.id};if(i>=0)products[i]=p}
            save();productDialog=false
        }
        if(categoryDialog)CategoryDialog({categoryDialog=false}){n->
            if(categories.none{it.name.equals(n,true)}){categories.add(Category(UUID.randomUUID().toString(),n));save()}else message="Kategori sudah ada"
            categoryDialog=false
        }
        message?.let{AlertDialog(onDismissRequest={message=null},title={Text("WarungKu")},text={Text(it)},confirmButton={TextButton(onClick={message=null}){Text("Tutup")}})}
    }
}
@Composable private fun StatCard(title:String,value:String,modifier:Modifier=Modifier){Card(modifier){Column(Modifier.padding(14.dp)){Text(title,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(value,fontSize=19.sp,fontWeight=FontWeight.Bold)}}}
@Composable private fun Dashboard(modifier:Modifier,products:List<Product>,sales:List<Sale>){
    val key=SimpleDateFormat("yyyyMMdd",Locale.US).format(Date())
    val today=sales.filter{SimpleDateFormat("yyyyMMdd",Locale.US).format(Date(it.createdAt))==key}
    LazyColumn(modifier.fillMaxSize().padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        item{Text("Ringkasan hari ini",fontSize=22.sp,fontWeight=FontWeight.Bold)}
        item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){StatCard("Omzet",money(today.sumOf{it.total}),Modifier.weight(1f));StatCard("Laba/rugi",money(today.sumOf{it.profit}),Modifier.weight(1f))}}
        item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){StatCard("Transaksi",today.size.toString(),Modifier.weight(1f));StatCard("Jenis barang",products.size.toString(),Modifier.weight(1f))}}
        item{Text("Peringatan harga",fontWeight=FontWeight.Bold,fontSize=18.sp)}
        val losses=products.filter{it.price<it.cost}
        if(losses.isEmpty())item{Text("Tidak ada harga jual di bawah modal.",color=MaterialTheme.colorScheme.primary)}else items(losses){Text("⚠ "+it.name+": jual "+money(it.price)+" < modal "+money(it.cost),color=MaterialTheme.colorScheme.error)}
        item{Text("Transaksi terbaru",fontWeight=FontWeight.Bold,fontSize=18.sp)}
        items(sales.sortedByDescending{it.createdAt}.take(8)){SaleRow(it)}
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ProductScreen(modifier:Modifier,products:List<Product>,categories:List<Category>,onAdd:()->Unit,onEdit:(Product)->Unit,onDelete:(Product)->Unit){
    var query by remember{mutableStateOf("")};var category by remember{mutableStateOf("")}
    val list=products.filter{it.name.contains(query,true)&&(category.isBlank()||it.categoryId==category)}
    Column(modifier.fillMaxSize().padding(12.dp)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("Daftar barang",fontSize=21.sp,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Icon(Icons.Default.Add,null);Text("Tambah")}}
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Cari barang")},singleLine=true)
        Row(horizontalArrangement=Arrangement.spacedBy(5.dp),modifier=Modifier.padding(vertical=8.dp)){FilterChip(category.isBlank(),{category=""},label={Text("Semua")});categories.forEach{c->FilterChip(category==c.id,{category=c.id},label={Text(c.name)})}}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(list,key={it.id}){p->Card{Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically){
            if(p.image.isNotBlank())AsyncImage(p.image,null,Modifier.size(62.dp),contentScale=ContentScale.Crop)else Icon(Icons.Default.ShoppingBag,null,Modifier.size(48.dp))
            Column(Modifier.weight(1f).padding(horizontal=9.dp)){Text(p.name,fontWeight=FontWeight.Bold);Text(money(p.price)+" / "+p.unit);Text("Modal "+money(p.cost),fontSize=12.sp);if(p.price<p.cost)Text("Harga di bawah modal",color=MaterialTheme.colorScheme.error,fontSize=12.sp)}
            Column{IconButton(onClick={onEdit(p)}){Icon(Icons.Default.Edit,"Edit")};IconButton(onClick={onDelete(p)}){Icon(Icons.Default.Delete,"Hapus")}}
        }}}}
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ProductDialog(existing:Product?,categories:List<Category>,image:String,onPick:()->Unit,onDismiss:()->Unit,onSave:(Product)->Unit){
    var name by remember(existing){mutableStateOf(existing?.name?:"")};var cat by remember(existing,categories){mutableStateOf(existing?.categoryId?:categories.firstOrNull()?.id.orEmpty())};var unit by remember(existing){mutableStateOf(existing?.unit?:"pcs")};var cost by remember(existing){mutableStateOf(existing?.cost?.toString()?:"")};var price by remember(existing){mutableStateOf(existing?.price?.toString()?:"")}
    AlertDialog(onDismissRequest=onDismiss,title={Text(if(existing==null)"Tambah barang" else "Edit barang")},text={Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
        OutlinedTextField(name,{name=it},label={Text("Nama barang")},singleLine=true)
        var expanded by remember{mutableStateOf(false)}
        ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it}){OutlinedTextField(categories.find{it.id==cat}?.name?:"Pilih kategori",{},readOnly=true,label={Text("Kategori")},trailingIcon={ExposedDropdownMenuDefaults.TrailingIcon(expanded)},modifier=Modifier.menuAnchor().fillMaxWidth());ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){categories.forEach{c->DropdownMenuItem(text={Text(c.name)},onClick={cat=c.id;expanded=false})}}}
        OutlinedTextField(unit,{unit=it},label={Text("Satuan")},singleLine=true)
        OutlinedTextField(cost,{cost=it.filter(Char::isDigit)},label={Text("Harga modal (Rp)")},singleLine=true)
        OutlinedTextField(price,{price=it.filter(Char::isDigit)},label={Text("Harga jual (Rp)")},singleLine=true)
        OutlinedButton(onClick=onPick){Icon(Icons.Default.AddPhotoAlternate,null);Text("Pilih foto barang")}
        if(image.isNotBlank())Text("Foto barang dipilih",color=MaterialTheme.colorScheme.primary)
        if(cost.isNotBlank()&&price.isNotBlank()&&(price.toLongOrNull()?:0)<(cost.toLongOrNull()?:0))Text("Peringatan: harga jual di bawah modal.",color=MaterialTheme.colorScheme.error)
    }},confirmButton={TextButton(onClick={val c=cost.toLongOrNull();val p=price.toLongOrNull();if(name.isNotBlank()&&c!=null&&p!=null&&categories.isNotEmpty())onSave(Product(existing?.id?:UUID.randomUUID().toString(),name.trim(),cat,unit.ifBlank{"pcs"},c,p,image))}){Text("Simpan")}},dismissButton={TextButton(onClick=onDismiss){Text("Batal")}})
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SalesScreen(modifier:Modifier,products:List<Product>,sales:List<Sale>,onSave:(Product,Int,Long)->Unit){
    var productId by remember(products){mutableStateOf(products.firstOrNull()?.id.orEmpty())};var qty by remember{mutableStateOf("1")};var price by remember(products){mutableStateOf(products.firstOrNull()?.price?.toString()?:"")}
    val p=products.find{it.id==productId}
    LazyColumn(modifier.fillMaxSize().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
        item{Text("Catat penjualan",fontSize=22.sp,fontWeight=FontWeight.Bold)}
        item{if(products.isEmpty())Text("Tambahkan barang terlebih dahulu.")else Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            var expanded by remember{mutableStateOf(false)}
            ExposedDropdownMenuBox(expanded=expanded,onExpandedChange={expanded=it}){OutlinedTextField(p?.name?:"Pilih barang",{},readOnly=true,label={Text("Barang")},modifier=Modifier.menuAnchor().fillMaxWidth(),trailingIcon={ExposedDropdownMenuDefaults.TrailingIcon(expanded)});ExposedDropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){products.forEach{x->DropdownMenuItem(text={Text(x.name)},onClick={productId=x.id;price=x.price.toString();expanded=false})}}}
            OutlinedTextField(qty,{qty=it.filter(Char::isDigit)},label={Text("Jumlah")},singleLine=true)
            OutlinedTextField(price,{price=it.filter(Char::isDigit)},label={Text("Harga jual/unit")},singleLine=true)
            if(p!=null){val q=qty.toIntOrNull()?:0;val pr=price.toLongOrNull()?:0;val profit=q*(pr-p.cost);Text("Omzet "+money(q*pr)+" · "+(if(profit>=0)"Laba " else "Rugi ")+money(kotlin.math.abs(profit)),color=if(profit>=0)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error);Button(onClick={if(q>0)onSave(p,q,pr);qty="1";price=p.price.toString()},Modifier.fillMaxWidth()){Text("Simpan penjualan")}}
        }}
        item{Text("Riwayat penjualan",fontWeight=FontWeight.Bold,fontSize=18.sp)}
        items(sales.sortedByDescending{it.createdAt}){SaleRow(it)}
    }
}
@Composable private fun SaleRow(s:Sale){Card{Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(s.productName,fontWeight=FontWeight.SemiBold);Text(day(s.createdAt)+" · "+s.qty+" unit",fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)};Column(horizontalAlignment=Alignment.End){Text(money(s.total),fontWeight=FontWeight.Bold);Text("Laba/rugi "+money(s.profit),fontSize=12.sp,color=if(s.profit>=0)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)}}}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ReportScreen(modifier:Modifier,sales:List<Sale>){
    var period by remember{mutableStateOf("Harian")};val now=System.currentTimeMillis();val start=java.util.Calendar.getInstance().apply{timeInMillis=now;set(java.util.Calendar.HOUR_OF_DAY,0);set(java.util.Calendar.MINUTE,0);set(java.util.Calendar.SECOND,0);set(java.util.Calendar.MILLISECOND,0)}
    when(period){"Mingguan"->start.set(java.util.Calendar.DAY_OF_WEEK,java.util.Calendar.MONDAY);"Bulanan"->start.set(java.util.Calendar.DAY_OF_MONTH,1)}
    val rows=sales.filter{it.createdAt>=start.timeInMillis&&it.createdAt<=now}
    Column(modifier.fillMaxSize().padding(14.dp)){Text("Laporan",fontSize=22.sp,fontWeight=FontWeight.Bold);Row(horizontalArrangement=Arrangement.spacedBy(5.dp),modifier=Modifier.padding(vertical=10.dp)){listOf("Harian","Mingguan","Bulanan").forEach{FilterChip(period==it,{period=it},label={Text(it)})}}
        StatCard("Omzet",money(rows.sumOf{it.total}),Modifier.fillMaxWidth());StatCard("Modal terjual",money(rows.sumOf{it.cost*it.qty}),Modifier.fillMaxWidth());StatCard("Laba/rugi",money(rows.sumOf{it.profit}),Modifier.fillMaxWidth());Text(rows.size.toString()+" transaksi",fontWeight=FontWeight.Bold,modifier=Modifier.padding(8.dp));LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(rows.sortedByDescending{it.createdAt}){SaleRow(it)}}
    }
}
@Composable private fun CategoryScreen(modifier:Modifier,categories:List<Category>,products:List<Product>,onAdd:()->Unit,onDelete:(Category)->Unit){
    Column(modifier.fillMaxSize().padding(14.dp)){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("Kategori",fontSize=22.sp,fontWeight=FontWeight.Bold);Button(onClick=onAdd){Icon(Icons.Default.Add,null);Text("Tambah")}};LazyColumn{items(categories){c->ListItem(headlineContent={Text(c.name)},supportingContent={Text(products.count{it.categoryId==c.id}.toString()+" barang")},trailingContent={IconButton(onClick={onDelete(c)}){Icon(Icons.Default.Delete,"Hapus")}});Divider()}}}
}
@Composable private fun CategoryDialog(onDismiss:()->Unit,onSave:(String)->Unit){var name by remember{mutableStateOf("")};AlertDialog(onDismissRequest=onDismiss,title={Text("Kategori baru")},text={OutlinedTextField(name,{name=it},label={Text("Nama kategori")},singleLine=true)},confirmButton={TextButton(onClick={if(name.isNotBlank())onSave(name.trim())}){Text("Simpan")}},dismissButton={TextButton(onClick=onDismiss){Text("Batal")}})}
