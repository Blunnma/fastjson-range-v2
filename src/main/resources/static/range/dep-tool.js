/* 依赖探测工具（完整复用 1.0.0 DEP_PRESETS / check-class / 批量枚举 能力） */
(function(){
  var DEP_PRESETS=[
    {name:'Spring MVC',className:'org.springframework.web.bind.annotation.RequestMapping',note:'Spring MVC / Spring Boot Web 入口，常用于判断是否为 Web 应用'},
    {name:'Tomcat',className:'org.apache.catalina.startup.Tomcat',note:'嵌入式或传统 Tomcat 环境，影响 JSP 落点判断'},
    {name:'Commons-IO 2.0-2.6',className:'org.apache.commons.io.Charsets',note:'JDK8 Commons-IO 写文件旧字段链常用判断类'},
    {name:'Commons-IO 2.7-2.8',className:'org.apache.commons.io.file.Counters',note:'Commons-IO 2.7+ 新包结构判断类，写文件 payload 需要字段适配'},
    {name:'Commons-IO BOMInputStream',className:'org.apache.commons.io.input.BOMInputStream',note:'Commons-IO 读文件 bool 盲注链核心类'},
    {name:'Commons-IO ReaderInputStream',className:'org.apache.commons.io.input.ReaderInputStream',note:'读写文件链核心输入流类'},
    {name:'Commons-IO XmlStreamReader',className:'org.apache.commons.io.input.XmlStreamReader',note:'JDK8 写文件链触发类，2.7+ 字段名存在适配差异'},
    {name:'Commons-IO WriterOutputStream',className:'org.apache.commons.io.output.WriterOutputStream',note:'JDK8 写文件链输出流类'},
    {name:'Commons-IO FileWriterWithEncoding',className:'org.apache.commons.io.output.FileWriterWithEncoding',note:'JDK8 写文件链落地文件 writer 类'},
    {name:'Tomcat DBCP BasicDataSource',className:'org.apache.tomcat.dbcp.dbcp2.BasicDataSource',note:'1.2.24 / 1.2.47 BCEL 链常用类'},
    {name:'BCEL ClassLoader',className:'com.sun.org.apache.bcel.internal.util.ClassLoader',note:'BCEL 字节码加载类，低版本 JDK/依赖组合相关'},
    {name:'TemplatesImpl',className:'com.sun.org.apache.xalan.internal.xsltc.trax.TemplatesImpl',note:'TemplatesImpl 字节码加载链核心类'},
    {name:'C3P0',className:'com.mchange.v2.c3p0.DataSources',note:'C3P0 JNDI / URLClassLoader 相关链依赖'},
    {name:'C3P0 WrapperCPDS',className:'com.mchange.v2.c3p0.WrapperConnectionPoolDataSource',note:'C3P0 二次反序列化链常用类'},
    {name:'Groovy',className:'groovy.lang.GroovyShell',note:'Groovy RCE 链依赖，1.2.76~1.2.83 标签会用到'},
    {name:'AspectJ Tools',className:'org.aspectj.ajde.Ajde',note:'AspectJ 读文件/编译相关链依赖'},
    {name:'MyBatis',className:'org.apache.ibatis.type.Alias',note:'MyBatis 相关链或依赖识别'},
    {name:'Shiro',className:'org.apache.shiro.jndi.JndiObjectFactory',note:'Shiro JNDI 相关环境判断'},
    {name:'Commons Config 1.x',className:'org.apache.commons.configuration.JNDIConfiguration',note:'Commons Configuration 1.x JNDI 链'},
    {name:'Commons Config 2.x',className:'org.apache.commons.configuration2.JNDIConfiguration',note:'Commons Configuration 2.x JNDI 链'},
    {name:'MySQL 5.x',className:'com.mysql.jdbc.Buffer',note:'老版 mysql-connector-java fake mysql / 反序列化相关判断'},
    {name:'MySQL JDBC4Connection',className:'com.mysql.jdbc.JDBC4Connection',note:'MySQL 5.x JDBC 反序列化链常用类'},
    {name:'MySQL Interceptor',className:'com.mysql.jdbc.interceptors.ServerStatusDiffInterceptor',note:'MySQL 5.x autoDeserialize 链常用拦截器'},
    {name:'MySQL 8.x',className:'com.mysql.cj.jdbc.Driver',note:'新版 mysql-connector-j 环境判断'},
    {name:'Jackson',className:'com.fasterxml.jackson.databind.ObjectMapper',note:'常见 JSON 组件，辅助判断应用依赖栈'},
    {name:'XStream',className:'com.thoughtworks.xstream.XStream',note:'常见反序列化组件，辅助判断依赖栈'},
    {name:'Druid',className:'com.alibaba.druid.pool.DruidDataSource',note:'数据库连接池环境判断'},
    {name:'HikariCP',className:'com.zaxxer.hikari.HikariDataSource',note:'Spring Boot 常见连接池环境判断'}
  ];
  window.DEP_PRESETS=DEP_PRESETS;

  function esc(s){return String(s==null?'':s).replace(/[&<>"']/g,function(c){return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c];});}
  function fmt(txt){try{return JSON.stringify(JSON.parse(txt),null,2);}catch(e){return txt;}}
  function payloadFor(cn){return '{\n  "@type": "java.lang.Class",\n  "val": "'+String(cn).replace(/\\/g,'\\\\').replace(/"/g,'\\"')+'"\n}';}
  window.dependencyPayload=payloadFor;

  function checkClass(className){
    return fetch('/api/tools/check-class',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({className:className})}).then(function(r){return r.json();});
  }

  function mount(){
    var host=document.getElementById('depToolMount');
    if(!host||host.getAttribute('data-mounted')==='1')return;
    host.setAttribute('data-mounted','1');
    var chips=DEP_PRESETS.map(function(d,i){
      return '<button type="button" class="dep-chip" title="'+esc(d.className)+'" data-idx="'+i+'">'+esc(d.name)+'</button>';
    }).join('');
    host.innerHTML=
      '<div class="dep-tool">'+
        '<div class="dep-tool-row">'+
          '<input id="depInput" value="org.springframework.web.bind.annotation.RequestMapping" spellcheck="false" placeholder="输入完整类名">'+
          '<button class="btn primary" id="depCheckBtn">检测依赖</button>'+
        '</div>'+
        '<div class="btn-group">'+
          '<button class="btn" id="depBulkBtn">枚举常用依赖</button>'+
          '<button class="btn" id="depClearBtn">清空枚举结果</button>'+
          '<button class="btn" id="depResetBtn">重置本框</button>'+
        '</div>'+
        '<div class="dep-result" id="depResult"></div>'+
        '<div class="dep-presets">'+
          '<div class="dep-presets-head"><span>常用依赖标签</span><span>点击即替换主 Payload</span></div>'+
          '<div class="dep-preset-grid">'+chips+'</div>'+
        '</div>'+
        '<div class="dep-bulk-result" id="depBulk"></div>'+
      '</div>';

    document.getElementById('depCheckBtn').onclick=function(){doCheck();};
    document.getElementById('depBulkBtn').onclick=function(){doBulk();};
    document.getElementById('depClearBtn').onclick=function(){var b=document.getElementById('depBulk');b.className='dep-bulk-result';b.innerHTML='';};
    document.getElementById('depResetBtn').onclick=function(){document.getElementById('depInput').value='org.springframework.web.bind.annotation.RequestMapping';};
    Array.prototype.forEach.call(host.querySelectorAll('.dep-chip'),function(btn){
      btn.onclick=function(){
        var p=DEP_PRESETS[+btn.getAttribute('data-idx')];
        if(!p)return;
        document.getElementById('depInput').value=p.className;
        var ta=document.getElementById('expertPayload');
        if(ta){ta.value=fmt(payloadFor(p.className));}
        showToast('已替换主 Payload：'+p.name);
      };
    });
  }

  function doCheck(){
    var input=document.getElementById('depInput'),result=document.getElementById('depResult');
    var cn=(input.value||'').trim();
    if(!cn){showToast('请输入类名',true);return;}
    var ta=document.getElementById('expertPayload');
    if(ta)ta.value=fmt(payloadFor(cn));
    result.className='dep-result show';
    result.textContent='检测中...';
    checkClass(cn).then(function(d){
      result.className='dep-result '+(d.exists?'':'no')+' show';
      result.textContent=(d.exists?'存在：':'不存在：')+cn+'。'+(d.message||'')
        +(d.loadedAs?'；加载结果：'+d.loadedAs:'')
        +(d.classLoader?'；类加载器：'+d.classLoader:'')
        +(d.codeSource?'；来源：'+d.codeSource:'')
        +(d.implementationVersion&&d.implementationVersion!=='null'?'；版本：'+d.implementationVersion:'')
        +'。接口采用不初始化加载；如需观察 Fastjson 解析行为，可点「发送」把上方 Payload 发到 /api/parse。';
    }).catch(function(e){
      result.className='dep-result no show';
      result.textContent='检测失败：'+e.message;
    });
  }

  function renderBulk(rows){
    var box=document.getElementById('depBulk');if(!box)return;
    box.className='dep-bulk-result show';
    box.innerHTML=rows.map(function(r){
      var state=r.pending?'pending':(r.exists?'ok':'no');
      var status=r.pending?'检测中':(r.exists?'存在':'缺失');
      return '<div class="dep-bulk-row '+state+'"><div class="dep-bulk-status">'+status+'</div>'
        +'<div class="dep-bulk-name">'+esc(r.name)+'</div>'
        +'<div class="dep-bulk-note"><code>'+esc(r.className)+'</code><br>'+esc(r.note||'')
        +(r.message?'；'+esc(r.message):'')+'</div></div>';
    }).join('');
  }

  function doBulk(){
    var rows=DEP_PRESETS.map(function(d){return {name:d.name,className:d.className,note:d.note,pending:true};});
    renderBulk(rows);
    var ok=0;
    (function next(i){
      if(i>=rows.length){
        showToast('常用依赖枚举完成：'+ok+'/'+rows.length+' 存在');
        return;
      }
      checkClass(rows[i].className).then(function(d){
        rows[i].pending=false;
        rows[i].exists=!!d.exists;
        var m=d.message||'';
        if(d.codeSource)m+=(m?'；':'')+'来源='+d.codeSource;
        if(d.implementationVersion&&d.implementationVersion!=='null')m+=(m?'；':'')+'版本='+d.implementationVersion;
        rows[i].message=m;
        if(d.exists)ok++;
      }).catch(function(e){
        rows[i].pending=false;rows[i].exists=false;rows[i].message='检测失败：'+e.message;
      }).then(function(){
        renderBulk(rows);
        next(i+1);
      });
    })(0);
  }

  window.mountDepTool=mount;
  if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',mount);
  else mount();
})();
