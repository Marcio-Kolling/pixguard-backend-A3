package com.pixguard.android.data
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
class PixGuardApiTest {
 @Test fun loginCarriesCsrfAndCookieAndLogoutRefreshesToken(){
  val server=MockWebServer();server.start()
  try {
   server.enqueue(MockResponse().setHeader("Set-Cookie","JSESSIONID=initial; Path=/; HttpOnly").setBody("""{"token":"first","headerName":"X-CSRF-TOKEN"}"""))
   server.enqueue(MockResponse().setResponseCode(204).setHeader("Set-Cookie","JSESSIONID=rotated; Path=/; HttpOnly"))
   server.enqueue(MockResponse().setBody("""{"id":7,"nome":"Teste","email":"a+b@example.test"}"""))
   server.enqueue(MockResponse().setBody("""{"token":"second","headerName":"X-CSRF-TOKEN"}"""))
   server.enqueue(MockResponse().setResponseCode(204))
   val api=PixGuardApi(server.url("/").toString());assertEquals(7L,api.login("a+b@example.test","fake-password").id);api.logout()
   assertEquals("/api/auth/csrf",server.takeRequest().path)
   val login=server.takeRequest();assertEquals("POST",login.method);assertEquals("first",login.getHeader("X-CSRF-TOKEN"));assertEquals("JSESSIONID=initial",login.getHeader("Cookie"));assertTrue(login.body.readUtf8().contains("email=a%2Bb%40example.test"))
   assertEquals("JSESSIONID=rotated",server.takeRequest().getHeader("Cookie"))
   assertEquals("/api/auth/csrf",server.takeRequest().path)
   assertEquals("second",server.takeRequest().getHeader("X-CSRF-TOKEN"))
  } finally {server.shutdown()}
 }
 @Test fun failureNeverReturnsDemoCatalog(){
  val server=MockWebServer();server.start()
  try {server.enqueue(MockResponse().setResponseCode(503).setBody("""{"message":"Servidor indisponível"}"""));try {PixGuardApi(server.url("/").toString()).catalog();fail("Expected failure")}catch(e:ApiException){assertEquals(503,e.status);assertEquals("Servidor indisponível",e.message)}}finally{server.shutdown()}
 }

 @Test fun occurrenceCrudUsesRealEndpointsAndPreservesDecimal(){
  val server=MockWebServer();server.start()
  try {
   val api=PixGuardApi(server.url("/").toString())
   val row="""{"id":8,"tipoGolpeId":2,"descricao":"Descrição de teste","data":"2026-01-01","valor":12.34,"status":"PENDENTE"}"""
   val csrf="""{"token":"current","headerName":"X-CSRF-TOKEN"}"""
   server.enqueue(MockResponse().setBody(csrf));server.enqueue(MockResponse().setBody(row))
   val draft=OccurrenceDraft(typeId=2,description="Descrição de teste",date="2026-01-01",amount="12,34",status="PENDENTE")
   assertEquals("12.34",api.save(draft).amount);server.takeRequest();val post=server.takeRequest();assertEquals("POST",post.method);assertEquals("/api/ocorrencias",post.path);assertEquals(12.34,org.json.JSONObject(post.body.readUtf8()).getDouble("valor"),0.001)
   server.enqueue(MockResponse().setBody(csrf));server.enqueue(MockResponse().setBody(row));api.save(draft.copy(id=8));server.takeRequest();val put=server.takeRequest();assertEquals("PUT",put.method);assertEquals("/api/ocorrencias/8",put.path)
   server.enqueue(MockResponse().setBody(row));assertEquals(8L,api.detail(8).id);assertEquals("GET",server.takeRequest().method)
   server.enqueue(MockResponse().setBody(csrf));server.enqueue(MockResponse().setResponseCode(204));api.delete(8);server.takeRequest();val delete=server.takeRequest();assertEquals("DELETE",delete.method);assertEquals("current",delete.getHeader("X-CSRF-TOKEN"))
  }finally{server.shutdown()}
 }
 @Test fun riskSendsSnapshotAndAnswersAndUsesServerScore(){
  val server=MockWebServer();server.start()
  try {
   val api=PixGuardApi(server.url("/").toString())
   server.enqueue(MockResponse().setHeader("ETag","\"version-2\"").setBody("""{"perguntas":[{"id":9,"texto":"Pergunta?"}]}"""))
   val form=api.questionnaire();server.takeRequest()
   for(score in listOf(0,36,100)){
    server.enqueue(MockResponse().setBody("""{"token":"csrf","headerName":"X-CSRF-TOKEN"}"""));server.enqueue(MockResponse().setBody("""{"id":1,"pontuacao":$score,"classificacao":"BAIXO","criadoEm":"2026-01-01","orientacoes":["Orientação"]}"""))
    assertEquals(score,api.calculate(form,mapOf(9L to false)).score);server.takeRequest();val request=server.takeRequest();assertEquals("\"version-2\"",request.getHeader("If-Match"));assertEquals("/api/analises/calcular",request.path);assertFalse(org.json.JSONObject(request.body.readUtf8()).getJSONArray("respostas").getJSONObject(0).getBoolean("valor"))
   }
   try{api.calculate(form,emptyMap());fail("Incomplete questionnaire accepted")}catch(e:IllegalArgumentException){assertEquals("Responda todas as perguntas.",e.message)}
  }finally{server.shutdown()}
 }
 @Test fun staleQuestionnaireIsNotRetried(){
  val server=MockWebServer();server.start();try{
   server.enqueue(MockResponse().setBody("""{"token":"csrf","headerName":"X-CSRF-TOKEN"}"""));server.enqueue(MockResponse().setResponseCode(412).setBody("""{"message":"Atualize"}"""))
   try{PixGuardApi(server.url("/").toString()).calculate(Questionnaire("etag",listOf(Question(1,"Pergunta"))),mapOf(1L to true));fail("Expected stale response")}catch(e:ApiException){assertEquals(412,e.status)}
   assertEquals(2,server.requestCount)
  }finally{server.shutdown()}
 }
 @Test fun invalidAmountIsRejectedBeforeNetwork(){
  val draft=OccurrenceDraft(typeId=1,description="Descrição válida",date="2026-01-01",amount="12.345")
  try{draft.body();fail("Invalid amount accepted")}catch(e:IllegalArgumentException){assertTrue(e.message!!.contains("valor"))}
 }
}
