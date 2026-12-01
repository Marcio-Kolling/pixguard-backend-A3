package com.pixguard.android.data
import org.junit.Test
import org.junit.Assume.assumeTrue
import org.junit.Assert.*
import java.util.UUID
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** Explicit opt-in: creates an isolated synthetic user and cleans up only its own records. */
class LiveIntegrationTest {
 @Test fun accountAndOccurrenceAreSharedWithWebProxy(){
  val backend=System.getenv("PIXGUARD_TEST_API");val web=System.getenv("PIXGUARD_TEST_WEB")
  assumeTrue("Live test requires explicit API and Web URLs",backend!=null && web!=null)
  val android=PixGuardApi(backend!!);val browser=PixGuardApi(web!!)
  val email="integration.${UUID.randomUUID()}@example.test";val password=UUID.randomUUID().toString()+"aA1!"
  var userId:Long?=null;var occurrenceId:Long?=null
  try {
   android.register("Teste Android",email,password,password)
   userId=android.login(email,password).id
   assertEquals(userId,browser.login(email,password).id)
   val type=android.catalog().first()
   val draft=OccurrenceDraft(typeId=type.id,description="Registro sintético de integração Android Web",date=java.time.LocalDate.now().toString(),amount="23.45")
   val created=android.save(draft);occurrenceId=created.id
   assertEquals(created.id,browser.detail(created.id).id)
   browser.save(draft.copy(id=created.id,status="CONCLUIDA",amount="34.56"))
   assertEquals("CONCLUIDA",android.detail(created.id).status)
   assertEquals("34.56",android.detail(created.id).amount)
   android.updateProfile(userId,"Teste atualizado",email)
   assertEquals("Teste atualizado",browser.me().name)
   android.delete(created.id);occurrenceId=null
   try{browser.detail(created.id);fail("Deleted record still visible")}catch(e:ApiException){assertEquals(404,e.status)}
  }finally{
   occurrenceId?.let{android.delete(it)}
   // Explicitly authenticate a cleanup-only client; never touch existing user accounts.
   userId?.let{id->
    val client=OkHttpClient.Builder().cookieJar(SessionCookies()).build()
    fun csrf():JSONObject=client.newCall(Request.Builder().url(backend+"/api/auth/csrf").build()).execute().use{assertTrue(it.isSuccessful);JSONObject(it.body!!.string())}
    var token=csrf()
    client.newCall(Request.Builder().url(backend+"/api/auth/login").header(token.getString("headerName"),token.getString("token")).post(FormBody.Builder().add("email",email).add("senha",password).build()).build()).execute().use{assertTrue(it.isSuccessful)}
    token=csrf()
    client.newCall(Request.Builder().url(backend+"/api/usuarios/$id").header(token.getString("headerName"),token.getString("token")).delete(JSONObject().put("senha",password).toString().toRequestBody("application/json".toMediaType())).build()).execute().use{assertTrue("Temporary account cleanup failed: ${it.code}",it.isSuccessful)}
   }
  }
 }
}
