package com.pixguard.android.ui
import androidx.lifecycle.*
import com.pixguard.android.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

enum class Screen { HOME, REGISTER, PROFILE, CATALOG, OCCURRENCES, DETAIL, EDIT, ANALYZER, HISTORY }
data class ScreenState(val user:User?=null,val busy:Boolean=false,val error:String?=null,val notice:String?=null,val screen:Screen=Screen.HOME,val catalog:List<Scam> = emptyList(),val occurrences:Page<Occurrence>?=null,val selected:Occurrence?=null,val draft:OccurrenceDraft?=null,val form:Questionnaire?=null,val answers:Map<Long,Boolean> = emptyMap(),val result:Analysis?=null,val history:Page<Analysis>?=null)
class MainViewModel:ViewModel(){
 var editorDraft:OccurrenceDraft?=null
 var accountName=""
 var accountEmail=""
 private val api=PixGuardApi()
 private val mutable=MutableLiveData(ScreenState())
 val state:LiveData<ScreenState> = mutable
 private fun execute(action:suspend (ScreenState)->ScreenState){
  val previous=mutable.value?:ScreenState();if(previous.busy)return
  mutable.value=previous.copy(busy=true,error=null,notice=null)
  viewModelScope.launch {
   try{mutable.value=withContext(Dispatchers.IO){action(previous)}.copy(busy=false,error=null)}
   catch(e:Exception){if(e is CancellationException)throw e
    mutable.value=when {
     e is ApiException && e.status==401 -> {editorDraft=null;ScreenState(error="Sessão inválida ou credenciais incorretas. Entre novamente.")}
     e is ApiException && e.status==412 -> previous.copy(busy=false,form=null,answers=emptyMap(),result=null,error="As perguntas mudaram. Atualize o questionário e responda novamente.")
     else -> previous.copy(busy=false,error=if(e is ApiException || e is IllegalArgumentException)e.message else "Não foi possível conectar à API. Verifique o servidor e sua conexão.")
    }
   }
  }
 }
 private var syncJob:Job?=null
 fun startSync(){
  if(syncJob?.isActive==true)return
  syncJob=viewModelScope.launch {
   while(isActive){
    val snapshot=mutable.value
    if(snapshot?.user!=null && !snapshot.busy && snapshot.screen in listOf(Screen.OCCURRENCES,Screen.DETAIL)){
     try {
      val fresh=withContext(Dispatchers.IO){
       if(snapshot.screen==Screen.DETAIL) snapshot.copy(selected=api.detail(requireNotNull(snapshot.selected).id),error=null)
       else snapshot.copy(occurrences=api.occurrences(snapshot.occurrences?.page?:0),error=null)
      }
      // A navigation, edit, or write that started during the read wins over its response.
      if(mutable.value===snapshot && fresh!=snapshot)mutable.value=fresh
     }catch(e:Exception){
      if(e is CancellationException)throw e
      if(mutable.value===snapshot) {
       val next=when {
        e is ApiException && e.status==401 -> {editorDraft=null;ScreenState(error="Sessão expirada. Entre novamente.")}
        e is ApiException && e.status==404 && snapshot.screen==Screen.DETAIL -> snapshot.copy(screen=Screen.OCCURRENCES,selected=null,occurrences=null,notice="Este registro foi removido. Atualizando lista…")
        else -> snapshot.copy(error="Não foi possível sincronizar. Tentaremos novamente; os dados exibidos podem estar desatualizados.")
       }
       if(next!=snapshot)mutable.value=next
      }
     }
    }
    delay(5000)
   }
  }
 }
 fun stopSync(){syncJob?.cancel();syncJob=null}
 private fun afterWrite(s:ScreenState,message:String):ScreenState {
  val next=s.copy(screen=Screen.OCCURRENCES,occurrences=null,draft=null,selected=null,notice=message)
  return try{next.copy(occurrences=api.occurrences(0))}catch(e:Exception){if(e is CancellationException)throw e;next.copy(notice="$message Não foi possível atualizar a lista agora. Tentaremos novamente automaticamente.")}
 }
 fun login(email:String,password:String){if(email.isBlank()||password.isEmpty()){mutable.value=ScreenState(error="Informe e-mail e senha.");return};execute{ScreenState(user=api.login(email.trim(),password))}}
 fun registration(){if(mutable.value?.busy==true)return;mutable.value=ScreenState(screen=Screen.REGISTER)}
 fun showLogin(){if(mutable.value?.busy==true)return;mutable.value=ScreenState()}
 fun register(name:String,email:String,password:String,confirmation:String){
  accountName=name;accountEmail=email
  execute{api.register(name,email,password,confirmation);ScreenState(notice="Conta criada com sucesso. Entre com seu e-mail e senha.")}
 }
 fun profile(){val s=mutable.value?:return;val user=s.user?:return;accountName=user.name;accountEmail=user.email;mutable.value=s.copy(screen=Screen.PROFILE,error=null,notice=null)}
 fun updateProfile(name:String,email:String){accountName=name;accountEmail=email;execute{it.copy(user=api.updateProfile(requireNotNull(it.user).id,name,email),notice="Perfil atualizado com sucesso.")}}
 fun logout()=execute{api.logout();editorDraft=null;accountName="";accountEmail="";ScreenState()}
 fun catalog()=execute{it.copy(screen=Screen.CATALOG,catalog=api.catalog(),notice=null)}
 fun home(){if(mutable.value?.busy==true)return;mutable.value=ScreenState(user=mutable.value?.user)}
 fun occurrences(page:Int=0)=execute{it.copy(screen=Screen.OCCURRENCES,occurrences=api.occurrences(page),catalog=api.catalog(),selected=null,draft=null,notice=null)}
 fun detail(id:Long)=execute{it.copy(screen=Screen.DETAIL,selected=api.detail(id),notice=null)}
 fun edit(existing:Occurrence?=null){val s=mutable.value?:return;editorDraft=existing?.let{OccurrenceDraft(it.id,it.typeId,it.description,it.date,it.amount,it.status)}?:OccurrenceDraft();mutable.value=s.copy(screen=Screen.EDIT,error=null,notice=null,draft=existing?.let{OccurrenceDraft(it.id,it.typeId,it.description,it.date,it.amount,it.status)}?:OccurrenceDraft())}
 // Update the draft without redrawing the editor on each keystroke; it survives rotation and failed requests.
 fun draft(value:OccurrenceDraft){editorDraft=value}
 fun save()=execute { s->api.save(requireNotNull(editorDraft));editorDraft=null;afterWrite(s,"Ocorrência salva.") }
 fun delete()=execute {s->api.delete(requireNotNull(s.selected).id);afterWrite(s,"Ocorrência excluída.")}
 fun analyzer()=execute{it.copy(screen=Screen.ANALYZER,form=api.questionnaire(),answers=emptyMap(),result=null,notice=null)}
 fun answer(id:Long,value:Boolean){val s=mutable.value?:return;mutable.value=s.copy(answers=s.answers+(id to value),result=null,error=null)}
 fun calculate()=execute{it.copy(result=api.calculate(requireNotNull(it.form),it.answers),notice="Análise concluída.")}
 fun history(page:Int=0)=execute{it.copy(screen=Screen.HISTORY,history=api.history(page),notice=null)}
}
