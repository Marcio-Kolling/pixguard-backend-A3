package com.pixguard.android.data
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class AccountTest {
 @Test fun registrationUsesCsrfAndOnlyAllowedFields(){val server=MockWebServer();server.start();try{
  server.enqueue(MockResponse().setBody("""{"token":"csrf","headerName":"X-CSRF-TOKEN"}"""));server.enqueue(MockResponse().setResponseCode(201).setBody("{}"))
  PixGuardApi(server.url("/").toString()).register(" Pessoa "," pessoa@example.test ","Password12345!","Password12345!")
  assertEquals("/api/auth/csrf",server.takeRequest().path);val request=server.takeRequest();assertEquals("POST",request.method);assertEquals("/api/usuarios",request.path);assertEquals("csrf",request.getHeader("X-CSRF-TOKEN"));val body=JSONObject(request.body.readUtf8());assertEquals(setOf("nome","email","senha"),body.keys().asSequence().toSet());assertEquals("Pessoa",body.getString("nome"));assertEquals("pessoa@example.test",body.getString("email"))
 }finally{server.shutdown()}}
 @Test fun invalidRegistrationNeverCallsNetwork(){val api=PixGuardApi("http://127.0.0.1:1");val examples=listOf("short" to "short", "Password12345!" to "different", "é".repeat(37) to "é".repeat(37));examples.forEach{(password,confirmation)->try{api.register("Pessoa","pessoa@example.test",password,confirmation);fail("Should reject invalid input")}catch(expected:IllegalArgumentException){assertNotNull(expected.message)}}}
 @Test fun duplicateEmailIsReportedWithoutRetry(){val server=MockWebServer();server.start();try{
  server.enqueue(MockResponse().setBody("""{"token":"csrf","headerName":"X-CSRF-TOKEN"}"""));server.enqueue(MockResponse().setResponseCode(409).setBody("""{"message":"E-mail já cadastrado"}"""))
  try{PixGuardApi(server.url("/").toString()).register("Pessoa","pessoa@example.test","Password12345!","Password12345!");fail("Expected conflict")}catch(e:ApiException){assertEquals(409,e.status);assertTrue(e.message!!.contains("E-mail"))};assertEquals(2,server.requestCount)
 }finally{server.shutdown()}}
 @Test fun profileUsesPutAndServerValues(){val server=MockWebServer();server.start();try{
  server.enqueue(MockResponse().setBody("""{"token":"csrf","headerName":"X-CSRF-TOKEN"}"""));server.enqueue(MockResponse().setBody("""{"id":7,"nome":"Novo nome","email":"novo@example.test"}"""))
  val result=PixGuardApi(server.url("/").toString()).updateProfile(7,"Novo nome","novo@example.test");assertEquals("Novo nome",result.name);server.takeRequest();val request=server.takeRequest();assertEquals("PUT",request.method);assertEquals("/api/usuarios/7",request.path);assertFalse(JSONObject(request.body.readUtf8()).has("senha"))
 }finally{server.shutdown()}}
}
