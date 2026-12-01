package com.pixguard.android.data

import com.pixguard.android.BuildConfig
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import java.math.BigDecimal
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class User(val id: Long, val name: String, val email: String)
data class Scam(val name: String, val description: String, val id:Long=0)
data class Occurrence(val id:Long,val typeId:Long,val description:String,val date:String,val amount:String,val status:String)
data class Question(val id:Long,val text:String)
data class Questionnaire(val etag:String,val questions:List<Question>)
data class Analysis(val id:Long,val score:Int?,val classification:String,val date:String,val guidance:List<String>)
data class Page<T>(val rows:List<T>,val page:Int,val pages:Int)
data class OccurrenceDraft(val id:Long?=null,val typeId:Long=0,val description:String="",val date:String=java.time.LocalDate.now().toString(),val amount:String="",val status:String="EM_ANALISE") {
 fun body():JSONObject {
  require(typeId>0){"Selecione o tipo de golpe."}
  require(description.trim().length in 10..10000){"A descrição deve conter entre 10 e 10000 caracteres."}
  val parsedDate=runCatching{java.time.LocalDate.parse(date)}.getOrNull()
  require(parsedDate!=null && !parsedDate.isAfter(java.time.LocalDate.now())){"Informe uma data válida, não futura (AAAA-MM-DD)."}
  val value=amount.replace(',','.').toBigDecimalOrNull()
  require(value!=null && value>=BigDecimal.ZERO && value.stripTrailingZeros().scale()<=2 && value<BigDecimal("10000000000000")){"Informe um valor válido, com até duas casas decimais."}
  require(status in listOf("EM_ANALISE","PENDENTE","CONCLUIDA")){"Status inválido."}
  return JSONObject().put("tipoGolpeId",typeId).put("descricao",description.trim()).put("data",date).put("valor",value).put("status",status)
 }
}
class ApiException(val status: Int, message: String): IOException(message)
class SessionCookies: CookieJar {
 private val cookies = mutableListOf<Cookie>()
 @Synchronized override fun saveFromResponse(url: HttpUrl, incoming: List<Cookie>) { incoming.forEach { next -> cookies.removeAll { it.name == next.name && it.domain == next.domain && it.path == next.path }; cookies.add(next) } }
 @Synchronized override fun loadForRequest(url: HttpUrl): List<Cookie> { cookies.removeAll { it.expiresAt <= System.currentTimeMillis() }; return cookies.filter { it.matches(url) } }
 @Synchronized fun clear() = cookies.clear()
}
class PixGuardApi(private val base: String = BuildConfig.API_BASE_URL) {
 private val cookies = SessionCookies()
 private val client = OkHttpClient.Builder().cookieJar(cookies).callTimeout(20,TimeUnit.SECONDS).retryOnConnectionFailure(false).followRedirects(false).build()
 private fun request(path:String, method:String="GET", body:RequestBody?=null, headers:Map<String,String> = emptyMap(), onResponse:(Response)->Unit = {}):String {
  val builder=Request.Builder().url(base.trimEnd('/')+path).header("Accept","application/json")
  headers.forEach { (key,value)->builder.header(key,value) }
  builder.method(method,body)
  client.newCall(builder.build()).execute().use { response ->
   val text=response.body?.string().orEmpty()
   if(!response.isSuccessful) {
    val message=runCatching {
     val error=JSONObject(text)
     val fields=error.optJSONObject("fieldErrors")
     val details=fields?.keys()?.asSequence()?.map{fields.optString(it)}?.filter{it.isNotBlank()}?.toList().orEmpty()
     (listOf(error.optString("message"))+details).filter{it.isNotBlank()}.distinct().joinToString(" ")
    }.getOrDefault("").ifBlank { "Não foi possível concluir a operação (${response.code})." }
    throw ApiException(response.code,message)
   }
   onResponse(response)
   return text
  }
 }
 private fun mutate(path:String,body:RequestBody,method:String="POST",headers:Map<String,String> = emptyMap()):String {
  val csrf=JSONObject(request("/api/auth/csrf"))
  return request(path,method,body,headers + mapOf(csrf.getString("headerName") to csrf.getString("token")))
 }
 fun register(name:String,email:String,password:String,confirmation:String) {
  AccountValidation.registration(name,email,password,confirmation)
  mutate("/api/usuarios",jsonBody(JSONObject().put("nome",name.trim()).put("email",email.trim()).put("senha",password)))
 }
 fun updateProfile(id:Long,name:String,email:String):User {
  AccountValidation.profile(name,email)
  val result=JSONObject(mutate("/api/usuarios/$id",jsonBody(JSONObject().put("nome",name.trim()).put("email",email.trim())),"PUT"))
  return User(result.getLong("id"),result.getString("nome"),result.getString("email"))
 }
 fun login(email:String,password:String):User {
  mutate("/api/auth/login",FormBody.Builder().add("email",email).add("senha",password).build())
  return me()
 }
 fun me():User { val data=JSONObject(request("/api/auth/me"));return User(data.getLong("id"),data.getString("nome"),data.getString("email")) }
 fun logout(){mutate("/api/auth/logout",ByteArray(0).toRequestBody());cookies.clear()}
 fun catalog():List<Scam>{val data=JSONArray(request("/api/public/tipos-golpe"));return (0 until data.length()).map { val row=data.getJSONObject(it);Scam(row.getString("nome"),row.getString("descricao"),row.getLong("id")) }}

 private fun jsonBody(value:JSONObject)=value.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
 private fun occurrence(o:JSONObject)=Occurrence(o.getLong("id"),o.getLong("tipoGolpeId"),o.getString("descricao"),o.getString("data"),o.get("valor").toString(),o.getString("status"))
 fun occurrences(page:Int=0):Page<Occurrence>{val data=JSONObject(request("/api/ocorrencias?page=$page&size=10"));val rows=data.getJSONArray("content");return Page((0 until rows.length()).map{occurrence(rows.getJSONObject(it))},data.getInt("number"),data.getInt("totalPages"))}
 fun detail(id:Long)=occurrence(JSONObject(request("/api/ocorrencias/$id")))
 fun save(draft:OccurrenceDraft):Occurrence {val body=jsonBody(draft.body());return occurrence(JSONObject(mutate(if(draft.id==null)"/api/ocorrencias" else "/api/ocorrencias/${draft.id}",body,if(draft.id==null)"POST" else "PUT")))}
 fun delete(id:Long){mutate("/api/ocorrencias/$id",ByteArray(0).toRequestBody(),"DELETE")}
 fun questionnaire():Questionnaire {
  var etag:String?=null
  val data=JSONObject(request("/api/perguntas/formulario",onResponse={etag=it.header("ETag")}))
  val rows=data.getJSONArray("perguntas")
  require(!etag.isNullOrBlank() && rows.length()>0){"Questionário indisponível. Tente atualizar."}
  return Questionnaire(etag!!,(0 until rows.length()).map{val q=rows.getJSONObject(it);Question(q.getLong("id"),q.getString("texto"))})
 }
 private fun analysis(o:JSONObject):Analysis {val guide=o.optJSONArray("orientacoes")?:JSONArray();return Analysis(o.getLong("id"),if(o.isNull("pontuacao"))null else o.getInt("pontuacao"),o.optString("classificacao","RASCUNHO"),o.getString("criadoEm"),(0 until guide.length()).map{guide.getString(it)})}
 fun calculate(form:Questionnaire,answers:Map<Long,Boolean>):Analysis {
  require(form.questions.all{answers.containsKey(it.id)}){"Responda todas as perguntas."}
  val rows=JSONArray();form.questions.forEach{rows.put(JSONObject().put("perguntaId",it.id).put("valor",answers.getValue(it.id)))}
  return analysis(JSONObject(mutate("/api/analises/calcular",jsonBody(JSONObject().put("respostas",rows)),headers=mapOf("If-Match" to form.etag))))
 }
 fun history(page:Int=0):Page<Analysis>{val data=JSONObject(request("/api/analises?page=$page&size=10"));val rows=data.getJSONArray("content");return Page((0 until rows.length()).map{analysis(rows.getJSONObject(it))},data.getInt("number"),data.getInt("totalPages"))}
}
