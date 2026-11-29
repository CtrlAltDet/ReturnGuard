package com.ctrlaltdet.returnguard
import android.Manifest
import android.app.*
import android.os.*
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.widget.*
import androidx.work.*
import org.json.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
 private val prefs by lazy { getSharedPreferences("receipts", MODE_PRIVATE) }
 private val green=Color.rgb(18,61,53)
 private var photo:String?=null
 private var photoButton:Button?=null
 private fun records()=JSONArray(prefs.getString("items","[]"))
 private fun save(a:JSONArray){prefs.edit().putString("items",a.toString()).apply()}
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 override fun onCreate(state:Bundle?){
  super.onCreate(state)
  getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("returns","Return reminders",NotificationManager.IMPORTANCE_DEFAULT))
  if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),1)
  WorkManager.getInstance(this).enqueueUniquePeriodicWork("returns",ExistingPeriodicWorkPolicy.KEEP,PeriodicWorkRequestBuilder<ReminderWorker>(12,TimeUnit.HOURS).build())
  dashboard()
 }
 private fun label(s:String,size:Float=16f)=TextView(this).apply{text=s;textSize=size;setTextColor(green);setPadding(0,dp(6),0,dp(6))}
 private fun button(s:String,action:()->Unit)=Button(this).apply{text=s;setOnClickListener{action()}}
 private fun screen():LinearLayout{
  val scroll=ScrollView(this)
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(24),dp(48),dp(24),dp(32));setBackgroundColor(Color.rgb(244,248,245))}
  scroll.addView(root);setContentView(scroll);return root
 }
 private fun money(n:Double)=java.text.NumberFormat.getCurrencyInstance(java.util.Locale.US).format(n)
 private fun dashboard(){
  val root=screen()
  root.addView(label("ReturnGuard",32f));root.addView(label("Protect every purchase.",18f))
  val a=records();val today=LocalDate.now()
  val items=(0 until a.length()).map{a.getJSONObject(it)}.sortedBy{it.getString("deadline")}
  val active=items.filter{!it.optBoolean("returned")&&!LocalDate.parse(it.getString("deadline")).isBefore(today)}
  root.addView(label("Protected value: "+money(active.sumOf{it.optDouble("price",0.0)}),22f))
  root.addView(label(active.size.toString()+" active returns • "+active.count{ChronoUnit.DAYS.between(today,LocalDate.parse(it.getString("deadline")))<=7}+" due soon"))
  root.addView(button("+ Add receipt"){editor(null)})
  if(items.isEmpty())root.addView(label("No receipts yet. Add your first purchase."))
  for(o in items){
   val days=ChronoUnit.DAYS.between(today,LocalDate.parse(o.getString("deadline")))
   val status=when{ o.optBoolean("returned")->"Returned";days<0->"Expired";days==0L->"Due today";else->days.toString()+" days remaining"}
   val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(12));setBackgroundColor(Color.WHITE)}
   card.addView(label(o.getString("name"),22f));card.addView(label(o.getString("store")+" • "+money(o.optDouble("price"))));card.addView(label(status+" • "+o.getString("deadline")))
   card.addView(button("View / edit"){editor(o)})
   root.addView(card,LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(12)})
  }
 }
 private fun editor(old:JSONObject?){
  val root=screen();root.addView(label(if(old==null)"Add receipt" else "Edit receipt",28f))
  fun field(title:String,value:String,type:Int=1):EditText{
   root.addView(label(title));return EditText(this).apply{setText(value);inputType=type;root.addView(this)}
  }
  val name=field("Product",old?.optString("name")?:"")
  val store=field("Retailer",old?.optString("store")?:"")
  val price=field("Price (USD)",old?.optString("price")?:"",8194)
  val deadline=field("Return deadline (YYYY-MM-DD)",old?.optString("deadline")?:LocalDate.now().plusDays(30).toString())
  deadline.isFocusable=false
  deadline.setOnClickListener{
   val d=LocalDate.parse(deadline.text.toString())
   DatePickerDialog(this,{_,y,m,day->deadline.setText(LocalDate.of(y,m+1,day).toString())},d.year,d.monthValue-1,d.dayOfMonth).show()
  }
  photo=old?.optString("photo")?.takeIf{it.isNotBlank()}
  photoButton=button(if(photo==null)"Attach receipt photo" else "Replace receipt photo"){
   startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="image/*";addCategory(Intent.CATEGORY_OPENABLE);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)},20)
  };root.addView(photoButton)
  if(photo!=null)root.addView(button("Open saved photo"){try{startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(android.net.Uri.parse(photo),"image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(e:Exception){Toast.makeText(this,"Photo unavailable",Toast.LENGTH_SHORT).show()}})
  val returned=CheckBox(this).apply{text="Returned";isChecked=old?.optBoolean("returned")?:false};root.addView(returned)
  root.addView(button("Save receipt"){
   val p=price.text.toString().toDoubleOrNull()
   if(name.text.isBlank()||store.text.isBlank()||p==null||!p.isFinite()||p<0){Toast.makeText(this,"Enter product, retailer and valid price",Toast.LENGTH_LONG).show();return@button}
   val id=old?.optString("id")?:UUID.randomUUID().toString()
   val o=JSONObject().put("id",id).put("name",name.text.toString()).put("store",store.text.toString()).put("price",p).put("deadline",deadline.text.toString()).put("photo",photo?:"").put("returned",returned.isChecked)
   val a=records();val b=JSONArray()
   for(i in 0 until a.length())if(a.getJSONObject(i).optString("id")!=id)b.put(a.getJSONObject(i))
   b.put(o);save(b);dashboard()
  })
  if(old!=null)root.addView(button("Delete receipt"){AlertDialog.Builder(this).setMessage("Delete this receipt?").setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->val a=records();val b=JSONArray();for(i in 0 until a.length())if(a.getJSONObject(i).optString("id")!=old.optString("id"))b.put(a.getJSONObject(i));save(b);dashboard()}.show()})
  root.addView(button("Cancel"){dashboard()})
 }
 @Deprecated("Legacy activity result")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data)
  if(requestCode==20&&resultCode==RESULT_OK){val uri=data?.data?:return;try{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);photo=uri.toString();photoButton?.text="Photo attached"}catch(e:Exception){Toast.makeText(this,"Unable to retain photo",Toast.LENGTH_SHORT).show()}}
 }
}
class ReminderWorker(context:android.content.Context,params:WorkerParameters):Worker(context,params){
 override fun doWork():Result{
  val p=applicationContext.getSharedPreferences("receipts",0)
  val a=JSONArray(p.getString("items","[]"));val today=LocalDate.now()
  if(Build.VERSION.SDK_INT>=33&&applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return Result.success()
  val nm=applicationContext.getSystemService(NotificationManager::class.java)
  nm.createNotificationChannel(NotificationChannel("returns","Return reminders",NotificationManager.IMPORTANCE_DEFAULT))
  for(i in 0 until a.length()){
   val o=a.getJSONObject(i);if(o.optBoolean("returned"))continue
   val days=ChronoUnit.DAYS.between(today,LocalDate.parse(o.getString("deadline")))
   if(days !in 0L..7L)continue
   val key="notified_"+o.getString("id")+"_"+today
   if(p.getBoolean(key,false))continue
   val intent=PendingIntent.getActivity(applicationContext,0,Intent(applicationContext,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
   nm.notify(o.getString("id").hashCode(),Notification.Builder(applicationContext,"returns").setSmallIcon(R.drawable.ic_guard).setContentTitle("Return deadline approaching").setContentText(o.getString("name")+" • "+days+" days remaining").setContentIntent(intent).setAutoCancel(true).build())
   p.edit().putBoolean(key,true).apply()
  }
  return Result.success()
 }
}
