package com.pixguard.android.ui
import android.os.Bundle
import android.graphics.Typeface
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import com.pixguard.android.R
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.text.TextWatcher
import android.text.Editable
import com.pixguard.android.data.*
import java.time.LocalDate
import androidx.activity.OnBackPressedCallback
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity:ComponentActivity(){
 private val model:MainViewModel by viewModels()
 private lateinit var content:LinearLayout
 private var email=""
 private var renderedScreen:Screen?=null
 private var scrollView:ScrollView?=null
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);email=savedInstanceState?.getString("email").orEmpty();onBackPressedDispatcher.addCallback(this,object:OnBackPressedCallback(true){override fun handleOnBackPressed(){val state=model.state.value
 if(state?.busy==true)return
 when(state?.screen){
 Screen.REGISTER->model.showLogin()
 Screen.DETAIL->model.occurrences(state.occurrences?.page?:0)
 Screen.EDIT->AlertDialog.Builder(this@MainActivity).setTitle("Sair da edição?").setMessage("As alterações não salvas serão descartadas.").setNegativeButton("Continuar editando",null).setPositiveButton("Sair"){_,_->model.occurrences(state.occurrences?.page?:0)}.show()
 Screen.HOME,null->{isEnabled=false;onBackPressedDispatcher.onBackPressed();isEnabled=true}
 else->model.home()
 }}});model.state.observe(this){render(it)}}
 override fun onStart(){super.onStart();model.startSync()}
 override fun onStop(){model.stopSync();super.onStop()}
 override fun onSaveInstanceState(outState:Bundle){outState.putString("email",email);super.onSaveInstanceState(outState)}
 private fun dp(value:Int)=(value*resources.displayMetrics.density).toInt()
 private fun color(id:Int)=getColor(id)
 private fun shape(fill:Int,border:Int=fill,radius:Int=12)=GradientDrawable().apply{setColor(fill);cornerRadius=dp(radius).toFloat();setStroke(dp(1),border)}
 private fun space(top:Int=0,bottom:Int=8)=LinearLayout.LayoutParams(-1,-2).apply{setMargins(0,dp(top),0,dp(bottom))}
 private fun label(text:String,size:Float=16f){content.addView(TextView(this).apply{
  this.text=text;textSize=size;setTextColor(color(if(size>=20)R.color.pg_text else R.color.pg_muted))
  typeface=Typeface.create(resources.getFont(R.font.dm_sans),if(size>=20)Typeface.BOLD else Typeface.NORMAL)
  setLineSpacing(dp(3).toFloat(),1f)
  if(size>=20)ViewCompat.setAccessibilityHeading(this,true)
 },space(if(size>=20)12 else 0,if(size>=20)12 else 8))}
 private fun button(text:String,enabled:Boolean=true,action:()->Unit){
  val primary=text in setOf("Entrar","Criar minha conta","Salvar perfil","Salvar ocorrência","Calcular risco","Registrar ocorrência","Analisar uma situação")
  val danger=text=="Excluir ocorrência"
  val fill=color(if(primary)R.color.pg_primary else R.color.pg_surface)
  content.addView(Button(this).apply{
   this.text=text;isEnabled=enabled;isAllCaps=false;textSize=15f;minHeight=dp(52);minimumHeight=dp(52)
   typeface=Typeface.create(resources.getFont(R.font.dm_sans),Typeface.BOLD)
   setTextColor(color(if(primary)R.color.pg_surface else if(danger)R.color.pg_danger else R.color.pg_text))
   background=RippleDrawable(ColorStateList.valueOf(0x22008f80),shape(fill,if(primary)fill else color(R.color.pg_border)),null)
   alpha=if(enabled)1f else .45f;setPadding(dp(16),dp(12),dp(16),dp(12));setOnClickListener{action()}
  },space(4,8))
 }
 private fun field(title:String,type:Int,value:String=""):EditText {
  val caption=TextView(this).apply{text=title;textSize=13f;setTextColor(color(R.color.pg_text));typeface=Typeface.create(resources.getFont(R.font.dm_sans),Typeface.BOLD)}
  content.addView(caption,space(12,6))
  return EditText(this).apply {
   id=View.generateViewId();caption.labelFor=id;setSingleLine();inputType=type;hint=title;contentDescription=title;setText(value);isSaveEnabled=false
   textSize=16f;typeface=resources.getFont(R.font.dm_sans);minHeight=dp(52);setPadding(dp(14),dp(12),dp(14),dp(12))
   setTextColor(color(R.color.pg_text));setHintTextColor(color(R.color.pg_muted))
   background=StateListDrawable().apply{addState(intArrayOf(android.R.attr.state_focused),shape(color(R.color.pg_surface),color(R.color.pg_primary),8));addState(intArrayOf(),shape(color(R.color.pg_surface),color(R.color.pg_border),8))}
   content.addView(this,space(0,8))
  }
 }
 private fun card(block:()->Unit){
  val parent=content
  val panel=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=shape(color(R.color.pg_surface),color(R.color.pg_border));setPadding(dp(18),dp(12),dp(18),dp(16))}
  parent.addView(panel,space(0,16));content=panel
  try{block()}finally{content=parent}
 }
 private fun notice(text:String,error:Boolean){
  val label=TextView(this).apply{this.text=text;textSize=14f;setTextColor(color(if(error)R.color.pg_danger else R.color.pg_text));background=shape(color(if(error)R.color.pg_danger_soft else R.color.pg_accent));setPadding(dp(14),dp(14),dp(14),dp(14));accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE}
  content.addView(label,space(0,12))
 }
 private fun badge(text:String,tone:Int=R.color.pg_primary){content.addView(TextView(this).apply{this.text=text;textSize=13f;setTextColor(color(tone));typeface=Typeface.create(resources.getFont(R.font.dm_sans),Typeface.BOLD);background=shape(color(R.color.pg_accent));setPadding(dp(10),dp(6),dp(10),dp(6))},LinearLayout.LayoutParams(-2,-2).apply{bottomMargin=dp(10)})}
 private fun money(value:String)=runCatching{NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(value.toBigDecimal())}.getOrDefault(value)
 private fun date(value:String)=runCatching{LocalDate.parse(value.take(10)).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}.getOrDefault(value)
 private fun brand(root:LinearLayout){
  val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(20),dp(14),dp(20),dp(14));setBackgroundColor(color(R.color.pg_surface))}
  row.addView(ImageView(this).apply{setImageResource(R.drawable.ic_pixguard);importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO},LinearLayout.LayoutParams(dp(32),dp(32)))
  row.addView(TextView(this).apply{text=SpannableString("PixGuard.").apply{setSpan(ForegroundColorSpan(color(R.color.pg_primary)),3,9,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)};textSize=23f;setTextColor(color(R.color.pg_text));typeface=Typeface.create(resources.getFont(R.font.dm_sans),Typeface.BOLD);setPadding(dp(10),0,0,0)})
  root.addView(row)
 }
 private fun navigation(root:LinearLayout,state:ScreenState){
  val nav=LinearLayout(this).apply{setBackgroundColor(color(R.color.pg_surface));setPadding(dp(4),dp(6),dp(4),dp(6))}
  val choices=listOf(Triple("Início",state.screen==Screen.HOME,{model.home()}),Triple("Analisar",state.screen in listOf(Screen.ANALYZER,Screen.HISTORY),{model.analyzer()}),Triple("Registros",state.screen in listOf(Screen.OCCURRENCES,Screen.DETAIL,Screen.EDIT),{model.occurrences()}),Triple("Perfil",state.screen==Screen.PROFILE,{model.profile()}))
  choices.forEach{(title,selected,action)->nav.addView(Button(this).apply{text=title;isAllCaps=false;textSize=12f;minHeight=dp(48);setPadding(0,dp(8),0,dp(8));isEnabled=!state.busy;isSelected=selected;setTextColor(color(if(selected)R.color.pg_primary else R.color.pg_muted));background=shape(color(if(selected)R.color.pg_accent else R.color.pg_surface),radius=8);setOnClickListener{if(state.screen==Screen.EDIT)AlertDialog.Builder(this@MainActivity).setTitle("Sair da edição?").setMessage("As alterações não salvas serão descartadas.").setNegativeButton("Continuar",null).setPositiveButton("Sair"){_,_->action()}.show() else action()}},LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),0,dp(2),0)})}
  root.addView(nav)
 }
 private fun render(state:ScreenState){
  val previousScroll=if(renderedScreen==state.screen)scrollView?.scrollY?:0 else 0
  renderedScreen=state.screen
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(color(R.color.pg_background))}
  brand(root)
  val scroll=ScrollView(this);scrollView=scroll;scroll.isFillViewport=true
  content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(20),dp(20),dp(24))}
  scroll.addView(content);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
  if(state.user!=null)navigation(root,state)
  setContentView(root)
  ViewCompat.setOnApplyWindowInsetsListener(root){view,insets->val bars=insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime());view.setPadding(bars.left,bars.top,bars.right,bars.bottom);insets}
  scroll.post{scroll.scrollTo(0,previousScroll)}
  state.error?.let{notice(it,true)}
  state.notice?.let{notice(it,false)}
  if(state.busy){label("Aguarde…");content.addView(ProgressBar(this));return}
  if(state.user==null){
   badge("INFORMAÇÃO É PROTEÇÃO")
   label("Mais consciência.\nMais segurança com Pix.",28f)
   label("Reconheça sinais de golpes e organize seus registros em um só lugar.")
  }
  if(state.user==null && state.screen==Screen.REGISTER){card {
   label("Criar conta",24f)
   label("Sua conta pode ser usada no Android e no PixGuard Web.")
   val nameField=field("Nome",InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS,model.accountName)
   val emailField=field("E-mail",InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,model.accountEmail)
   val password=passwordField("Senha")
   val confirmation=passwordField("Confirmar senha")
   rememberAccountFields(nameField,emailField)
   label("Use pelo menos 12 caracteres. Confirme a mesma senha abaixo.")
   button("Criar minha conta"){
    val secret=password.text.toString();val repeated=confirmation.text.toString()
    email=emailField.text.toString()
    password.text.clear();confirmation.text.clear()
    model.register(nameField.text.toString(),email,secret,repeated)
   }
   button("Já tenho conta"){model.showLogin()}
  }}else if(state.user==null){card {
   label("Entrar na sua conta",24f)
   val emailField=field("E-mail",InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,email)
   val password=passwordField("Senha")
   button("Entrar"){email=emailField.text.toString();val secret=password.text.toString();password.text.clear();model.login(email,secret)}
   button("Criar conta"){model.accountEmail=emailField.text.toString();model.registration()}
   label("Use a mesma conta do PixGuard Web.",13f)
  }}else{
   when(state.screen){
    Screen.HOME->{
     badge("SEU ESPAÇO DE PROTEÇÃO")
     label("Olá, ${state.user.name}",28f)
     label("Informação para decidir com mais segurança.")
     card { label("Antes de fazer um Pix",20f);label("Avalie os sinais de alerta da situação com o analisador educativo.");button("Analisar uma situação"){model.analyzer()} }
     label("Sua conta",20f)
     button("Minhas ocorrências"){model.occurrences()}
     button("Histórico de análises"){model.history()}
     button("Biblioteca de golpes"){model.catalog()}
     button("Meu perfil"){model.profile()}
     button("Sair da conta"){model.logout()}
    }
    Screen.REGISTER->Unit
    Screen.PROFILE->{
     label("Meu perfil",24f)
     val nameField=field("Nome",InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS,model.accountName)
     val emailField=field("E-mail",InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,model.accountEmail)
     rememberAccountFields(nameField,emailField)
     button("Salvar perfil"){model.updateProfile(nameField.text.toString(),emailField.text.toString())}
    }
    Screen.CATALOG->{label("Biblioteca de golpes",24f);state.catalog.forEach{card{label(it.name,20f);label(it.description)}};button("Atualizar catálogo"){model.catalog()}}
    Screen.OCCURRENCES->{
     label("Minhas ocorrências",24f);label("Atualização automática a cada 5 segundos.",13f)
     button("Registrar ocorrência"){model.edit()}
     button("Atualizar lista"){model.occurrences()}
     state.occurrences?.let { page ->
      if(page.rows.isEmpty())label("Nenhuma ocorrência nesta página.")
      page.rows.forEach{o->card{label(typeName(state,o.typeId),20f);badge(statusLabel(o.status));label("${date(o.date)} · ${money(o.amount)}");button("Ver registro ${o.id}"){model.detail(o.id)}}}
      label("Página ${page.page+1} de ${maxOf(1,page.pages)}")
      button("Página anterior",page.page>0){model.occurrences(page.page-1)}
      button("Próxima página",page.page+1<page.pages){model.occurrences(page.page+1)}
     }
    }
    Screen.DETAIL->{state.selected?.let{o->
     label("Ocorrência ${o.id}",24f);label(typeName(state,o.typeId));label(o.description);label("Data: ${date(o.date)}");label("Valor: ${money(o.amount)}");badge(statusLabel(o.status))
     button("Editar ocorrência"){model.edit(o)}
     button("Excluir ocorrência"){AlertDialog.Builder(this).setTitle("Excluir ocorrência ${o.id}?").setMessage("Esta ação não pode ser desfeita.").setNegativeButton("Cancelar",null).setPositiveButton("Excluir"){_,_->model.delete()}.show()}
     button("Voltar à lista"){model.occurrences(state.occurrences?.page?:0)}
    }}
    Screen.EDIT->editor(state)
    Screen.ANALYZER->{
     label("Análise de risco",24f);label("Orientação educativa. Risco baixo não é garantia de segurança.")
     if(state.form==null)button("Atualizar questionário"){model.analyzer()}
     state.form?.let{form->
      form.questions.forEach{q->card{label(q.text);val group=RadioGroup(this);val yes=RadioButton(this).apply{id=View.generateViewId();text="Sim"};val no=RadioButton(this).apply{id=View.generateViewId();text="Não"};group.addView(yes);group.addView(no);state.answers[q.id]?.let{group.check(if(it)yes.id else no.id)};group.setOnCheckedChangeListener{_,id->model.answer(q.id,id==yes.id)};content.addView(group);listOf(yes,no).forEach{it.minHeight=dp(48);it.setTextColor(color(R.color.pg_text))}}}
      button("Calcular risco",form.questions.all{state.answers.containsKey(it.id)}){model.calculate()}
     }
     state.result?.let{analysisResult(it)}
     button("Nova análise"){model.analyzer()};button("Histórico"){model.history()}
    }
    Screen.HISTORY->{
     label("Histórico de análises",24f);button("Atualizar histórico"){model.history()}
     state.history?.let{page->if(page.rows.isEmpty())label("Nenhuma análise nesta página.");page.rows.forEach{analysisResult(it)};label("Página ${page.page+1} de ${maxOf(1,page.pages)}");button("Página anterior",page.page>0){model.history(page.page-1)};button("Próxima página",page.page+1<page.pages){model.history(page.page+1)}}
    }
   }
   if(state.screen!=Screen.HOME)button("Início"){model.home()}
  }
  label("PixGuard · Informação é proteção.\nPlataforma educativa. Não realiza operações bancárias.",12f)
 }
 private fun passwordField(title:String)=field(title,InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD).apply {
  transformationMethod=HiddenPasswordTransformation
  imeOptions=android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or android.view.inputmethod.EditorInfo.IME_ACTION_DONE
 }
 private fun rememberAccountFields(name:EditText,email:EditText){
  val watcher=object:TextWatcher{
   override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
   override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){model.accountName=name.text.toString();model.accountEmail=email.text.toString()}
   override fun afterTextChanged(s:Editable?){}
  }
  name.addTextChangedListener(watcher);email.addTextChangedListener(watcher)
 }
 private fun typeName(s:ScreenState,id:Long)=s.catalog.find{it.id==id}?.name?:"Tipo $id (inativo)"
 private fun statusLabel(status:String)=when(status){"EM_ANALISE"->"Em análise";"PENDENTE"->"Pendente";"CONCLUIDA"->"Concluída";else->status}
 private fun analysisResult(a:Analysis){card{
  label("Análise ${a.id}",20f);label(date(a.date),13f)
  val tone=when(a.classification){"ALTO"->R.color.pg_danger;"MODERADO"->R.color.pg_warning;else->R.color.pg_primary}
  val risk=when(a.classification){"ALTO"->"Risco alto";"MODERADO"->"Risco moderado";"BAIXO"->"Risco baixo";else->"Rascunho"}
  label(a.score?.let{"$it/100"}?:"Rascunho",32f);badge(risk,tone);a.guidance.forEach{label("• $it")}
 }}
 private fun editor(state:ScreenState){
  var draft=model.editorDraft?:state.draft?:OccurrenceDraft()
  label(if(draft.id==null)"Registrar ocorrência" else "Editar ocorrência",24f)
  val types=state.catalog.toMutableList();if(draft.typeId>0 && types.none{it.id==draft.typeId})types.add(Scam("Tipo inativo (manter atual)","",draft.typeId))
  label("Tipo de golpe")
  val spinner=Spinner(this);val names=listOf("Selecione um tipo")+types.map{it.name};spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,names);spinner.contentDescription="Tipo de golpe";spinner.setSelection(types.indexOfFirst{it.id==draft.typeId}+1);spinner.minimumHeight=dp(52);spinner.background=shape(color(R.color.pg_surface),color(R.color.pg_border),8);spinner.setPadding(dp(12),0,dp(12),0);content.addView(spinner,space())
  val description=field("Descrição",InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE,draft.description).apply{setSingleLine(false);minLines=3}
  val date=field("Data (AAAA-MM-DD)",InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_DATE,draft.date)
  button("Escolher data"){val current=runCatching{LocalDate.parse(date.text.toString())}.getOrDefault(LocalDate.now());DatePickerDialog(this,{_,y,m,d->date.setText(LocalDate.of(y,m+1,d).toString())},current.year,current.monthValue-1,current.dayOfMonth).apply{datePicker.maxDate=System.currentTimeMillis()}.show()}
  val amount=field("Valor (R$)",InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL,draft.amount)
  val statuses=listOf("EM_ANALISE","PENDENTE","CONCLUIDA");label("Status");val status=Spinner(this);status.contentDescription="Status";status.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,statuses.map{statusLabel(it)});status.setSelection(statuses.indexOf(draft.status).coerceAtLeast(0));status.minimumHeight=dp(52);status.background=shape(color(R.color.pg_surface),color(R.color.pg_border),8);status.setPadding(dp(12),0,dp(12),0);content.addView(status,space())
  fun capture(){draft=draft.copy(typeId=types.getOrNull(spinner.selectedItemPosition-1)?.id?:0,description=description.text.toString(),date=date.text.toString(),amount=amount.text.toString(),status=statuses[status.selectedItemPosition]);model.draft(draft)}
  val watcher=object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){capture()};override fun afterTextChanged(s:Editable?){}}
  listOf(description,date,amount).forEach{it.addTextChangedListener(watcher)}
  val listener=object:AdapterView.OnItemSelectedListener{override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){capture()};override fun onNothingSelected(parent:AdapterView<*>?){}}
  spinner.onItemSelectedListener=listener;status.onItemSelectedListener=listener
  button("Salvar ocorrência"){capture();model.save()}
  button("Cancelar"){model.occurrences(state.occurrences?.page?:0)}
 }
}
