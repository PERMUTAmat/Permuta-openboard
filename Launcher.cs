// Build with Windows .NET Framework csc.exe; no installation or NuGet required.
using System;
using System.IO;
using System.Text;
using System.Net;
using System.Net.Sockets;
using System.Diagnostics;
using System.Threading;
using System.Windows.Forms;
using System.Drawing;
using System.Collections.Generic;
using System.Security.Cryptography;
using System.Runtime.InteropServices;
using System.Management;

internal static class Permuta {
 static int Port=47832;
 static readonly string Root=AppDomain.CurrentDomain.BaseDirectory;
 static readonly string Data=Path.Combine(Root,"dados");
 static readonly object Gate=new object();
 static TcpListener Server;
 static NotifyIcon Tray;
 static readonly UTF8Encoding Utf8=new UTF8Encoding(false);
 static readonly string InstanceId=Fingerprint(Root);
 static readonly string PortFile=Path.Combine(Data,"servidor.port");
 static string Fingerprint(string value){using(var sha=SHA256.Create())return BitConverter.ToString(sha.ComputeHash(Utf8.GetBytes(value.ToUpperInvariant()))).Replace("-","");}
 static string ReadLocal(int port,string path){var request=(HttpWebRequest)WebRequest.Create("http://127.0.0.1:"+port+path);request.Proxy=null;request.Timeout=800;request.ReadWriteTimeout=800;using(var response=request.GetResponse())using(var reader=new StreamReader(response.GetResponseStream(),Utf8))return reader.ReadToEnd();}
 static bool IsOurServer(int port,bool legacy){try{return ReadLocal(port,"/api/health")==InstanceId;}catch(WebException e){var response=e.Response as HttpWebResponse;if(!legacy||response==null||response.StatusCode!=HttpStatusCode.NotFound)return false;}catch{return false;}
  // Older launchers had no health endpoint. Reuse only when both the served
  // application and the saved library exactly match this portable directory.
  try{string file=Path.Combine(Data,"biblioteca.json");return File.Exists(file)&&ReadLocal(port,"/index.html")==File.ReadAllText(Path.Combine(Root,"index.html"),Utf8)&&ReadLocal(port,"/api/state")==File.ReadAllText(file,Utf8);}catch{return false;}
 }
 static bool ReuseServer(){int existing;if(File.Exists(PortFile)&&int.TryParse(File.ReadAllText(PortFile),out existing)&&existing>0&&existing<65536&&IsOurServer(existing,false)){Port=existing;return true;}if(IsOurServer(47832,true)){Port=47832;return true;}return false;}
 static void StartListener(int preferred){Server=new TcpListener(IPAddress.Loopback,preferred);try{Server.Start();}catch(SocketException){Server.Stop();Server=new TcpListener(IPAddress.Loopback,0);Server.Start();}Port=((IPEndPoint)Server.LocalEndpoint).Port;File.WriteAllText(PortFile,Port.ToString(),Utf8);}
 [STAThread] static void Main(string[] args){
  Application.EnableVisualStyles();
  AppIdentity.SetCurrentProcessExplicitAppUserModelID(AppIdentity.Id);
  if(args.Length==1&&args[0]=="--create-shortcut"){AppIdentity.CreateShortcut(Root);return;}
  bool test=args.Length==1&&(args[0]=="--serve-test"||args[0]=="--serve-test-auto");
  if(test&&args[0]=="--serve-test"){Port=47839;Directory.CreateDirectory(Data);Server=new TcpListener(IPAddress.Loopback,Port);Server.Start();var testThread=new Thread(Listen);testThread.IsBackground=true;testThread.Start();Application.Run();return;}
  using(var mutex=new Mutex(false,"Local\\PermutaOpenboardStartup-"+InstanceId)){
   bool owns=false;
   try{try{owns=mutex.WaitOne(15000);}catch(AbandonedMutexException){owns=true;}if(!owns)throw new Exception("Outra inicialização está em andamento. Tente abrir novamente em alguns segundos.");Directory.CreateDirectory(Data);if(ReuseServer()){if(!test)Open();return;}StartListener(test?47839:47832);}
   catch(Exception e){MessageBox.Show("Não foi possível iniciar o Permuta Openboard.\n"+e.Message,"Permuta Openboard");return;}
   finally{if(owns)mutex.ReleaseMutex();}
   var thread=new Thread(Listen);thread.IsBackground=true;thread.Start();
   if(test){Application.Run();return;}
   Tray=new NotifyIcon();Tray.Icon=Icon.ExtractAssociatedIcon(Application.ExecutablePath);Tray.Text="Permuta Openboard — cadernos locais";
   var menu=new ContextMenuStrip();menu.Items.Add("Abrir Permuta Openboard",null,delegate{Open();});menu.Items.Add("Abrir pasta dos cadernos",null,delegate{Process.Start("explorer.exe",Data);});menu.Items.Add("Encerrar servidor",null,delegate{Application.Exit();});Tray.ContextMenuStrip=menu;Tray.DoubleClick+=delegate{Open();};Tray.Visible=true;
   Application.ApplicationExit+=delegate{Tray.Visible=false;Server.Stop();};Open();Application.Run();
  }
 }
 static void Open(){
  string edge=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86),"Microsoft\\Edge\\Application\\msedge.exe");
  string url="http://127.0.0.1:"+Port+"/";
  try{if(File.Exists(edge)){Process.Start(new ProcessStartInfo(edge,"--app="+url+" --user-data-dir=\""+Path.Combine(Data,"navegador")+"\" --no-first-run --start-maximized"){UseShellExecute=false});AppIdentity.ApplyToBrowser(Root);}else Process.Start(url);}
  catch(Exception e){MessageBox.Show("Abra "+url+" no navegador.\n"+e.Message,"Permuta Openboard");}
 }
 static void Listen(){while(true){try{var c=Server.AcceptTcpClient();ThreadPool.QueueUserWorkItem(delegate{Handle(c);});}catch{return;}}}
 static void Reply(NetworkStream s,int code,string type,byte[] body){string status=code==200?"OK":code==404?"Not Found":code==403?"Forbidden":"Bad Request";byte[] h=Utf8.GetBytes("HTTP/1.1 "+code+" "+status+"\r\nContent-Type: "+type+"\r\nContent-Length: "+body.Length+"\r\nConnection: close\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nContent-Security-Policy: default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; script-src 'self' 'wasm-unsafe-eval'; worker-src 'self' blob:; font-src 'self' data:; connect-src 'self' https://api.github.com; object-src 'none'; frame-ancestors 'none'\r\n\r\n");s.Write(h,0,h.Length);s.Write(body,0,body.Length);}
 static void Handle(TcpClient client){using(client){client.ReceiveTimeout=20000;client.SendTimeout=20000;try{var s=client.GetStream();var header=new List<byte>();int q;while((q=s.ReadByte())!=-1){header.Add((byte)q);int n=header.Count;if(n>=4&&header[n-4]==13&&header[n-3]==10&&header[n-2]==13&&header[n-1]==10)break;if(n>16384)throw new Exception("Header too large");}
  string[] lines=Utf8.GetString(header.ToArray()).Split(new[]{"\r\n"},StringSplitOptions.None);string[] request=lines[0].Split(' ');if(request.Length<2)return;string method=request[0],path=request[1].Split('?')[0],host="",origin="",fetchSite="",range="";int length=0;
  foreach(string line in lines){int i=line.IndexOf(':');if(i<0)continue;string key=line.Substring(0,i).Trim().ToLowerInvariant(),value=line.Substring(i+1).Trim();if(key=="range")range=value;if(key=="content-length")length=int.Parse(value);if(key=="host")host=value;if(key=="origin")origin=value;if(key=="sec-fetch-site")fetchSite=value;}
  string authority="127.0.0.1:"+Port;if(host!=authority||(origin!=""&&origin!="http://"+authority)||fetchSite=="cross-site"){Reply(s,403,"text/plain",Utf8.GetBytes("Forbidden"));return;}
  if(method=="GET"&&path=="/api/health"){Reply(s,200,"text/plain",Utf8.GetBytes(InstanceId));return;}
  if(path.StartsWith("/api/pdf/")){string[] bits=path.Substring(9).Split('/');string id=bits[0];if(!System.Text.RegularExpressions.Regex.IsMatch(id,"^[a-zA-Z0-9_-]{1,80}$"))throw new Exception();string folder=Path.Combine(Data,"pdf");Directory.CreateDirectory(folder);string file=Path.Combine(folder,id+".pdf"),temp=file+".tmp";
   if(method=="GET"&&bits.Length==1&&File.Exists(file)){using(var stream=new FileStream(file,FileMode.Open,FileAccess.Read,FileShare.Read)){long start=0,end=stream.Length-1;if(range.StartsWith("bytes=")){string[] r=range.Substring(6).Split('-');start=long.Parse(r[0]);if(r.Length>1&&r[1]!="")end=Math.Min(end,long.Parse(r[1]));}if(start<0||start>end||end>=stream.Length)throw new Exception();long count=end-start+1;string response="HTTP/1.1 "+(range==""?"200 OK":"206 Partial Content")+"\r\nContent-Type: application/pdf\r\nContent-Length: "+count+"\r\nAccept-Ranges: bytes\r\n"+(range==""?"":"Content-Range: bytes "+start+"-"+end+"/"+stream.Length+"\r\n")+"Cache-Control: no-store\r\nConnection: close\r\n\r\n";byte[] h=Utf8.GetBytes(response);s.Write(h,0,h.Length);stream.Position=start;byte[] buf=new byte[65536];while(count>0){int got=stream.Read(buf,0,(int)Math.Min(count,buf.Length));if(got<=0)break;s.Write(buf,0,got);count-=got;}}return;}
   if(method=="PUT"&&bits.Length==2&&length>0&&length<=2097152){if(bits[1]=="commit"){for(int left=length;left>0;left--)if(s.ReadByte()<0)throw new EndOfStreamException();if(!File.Exists(temp))throw new Exception();if(File.Exists(file))File.Delete(temp);else File.Move(temp,file);}else{long offset=long.Parse(bits[1]);using(var output=new FileStream(temp,offset==0?FileMode.Create:FileMode.Open,FileAccess.Write,FileShare.None)){if(output.Length!=offset||offset+length>536870912)throw new Exception();output.Position=offset;byte[] buf=new byte[65536];int left=length;while(left>0){int got=s.Read(buf,0,Math.Min(left,buf.Length));if(got<=0)throw new EndOfStreamException();output.Write(buf,0,got);left-=got;}output.Flush(true);}}Reply(s,200,"application/json",Utf8.GetBytes("{\"saved\":true}"));return;}
  }
  if(path=="/api/state"){
   string file=Path.Combine(Data,"biblioteca.json");
   if(method=="GET"){lock(Gate){Reply(s,200,"application/json; charset=utf-8",File.Exists(file)?File.ReadAllBytes(file):Utf8.GetBytes("{\"version\":1,\"books\":[]}"));}return;}
   if(method=="PUT"&&length>0&&length<268435456){byte[] body=new byte[length];int pos=0;while(pos<length){int got=s.Read(body,pos,length-pos);if(got==0)throw new EndOfStreamException();pos+=got;}string json=Utf8.GetString(body);var parser=new System.Web.Script.Serialization.JavaScriptSerializer();parser.MaxJsonLength=268435456;parser.RecursionLimit=200;var parsed=parser.DeserializeObject(json) as Dictionary<string,object>;if(parsed==null||!parsed.ContainsKey("version")||!parsed.ContainsKey("books"))throw new Exception("Invalid library");lock(Gate){string temp=file+".tmp";using(var fs=new FileStream(temp,FileMode.Create,FileAccess.Write,FileShare.None)){fs.Write(body,0,body.Length);fs.Flush(true);}if(File.Exists(file))File.Replace(temp,file,file+".bak",true);else File.Move(temp,file);}Reply(s,200,"application/json",Utf8.GetBytes("{\"saved\":true}"));return;}
  }
  if(method=="GET"){
   if(path=="/")path="/index.html";string name=path.TrimStart('/');var allowed=new Dictionary<string,string>{{"index.html","text/html; charset=utf-8"},{"style.css","text/css; charset=utf-8"},{"app.js","text/javascript; charset=utf-8"},{"library-save.js","text/javascript; charset=utf-8"},{"update-check.js","text/javascript; charset=utf-8"},{"file-gallery.js","text/javascript; charset=utf-8"},{"pdf-study.js","text/javascript; charset=utf-8"},{"pdf-split.js","text/javascript; charset=utf-8"},{"pdf-pages.js","text/javascript; charset=utf-8"},{"pdf-sources.js","text/javascript; charset=utf-8"},{"geometry.js","text/javascript; charset=utf-8"}};
   if(name.StartsWith("pdfjs/",StringComparison.Ordinal)&&!name.Contains("..")&&!name.Contains("\\")){string resource=Path.Combine(Root,name);if(!File.Exists(resource))resource=Path.Combine(Root,"vendor",name);if(File.Exists(resource)){Reply(s,200,name.EndsWith(".mjs")?"text/javascript":name.EndsWith(".wasm")?"application/wasm":"application/octet-stream",File.ReadAllBytes(resource));return;}}
   if(allowed.ContainsKey(name)){Reply(s,200,allowed[name],File.ReadAllBytes(Path.Combine(Root,name)));return;}
  }Reply(s,404,"text/plain",Utf8.GetBytes("Not found"));
 }catch{try{Reply(client.GetStream(),400,"text/plain",Utf8.GetBytes("Invalid request or storage error"));}catch{}}}}
}

// Give the portable launcher, its shortcut and its own Edge app window the
// same Windows identity. This makes taskbar pinning refer to the launcher.
internal static class AppIdentity {
 internal const string Id="Permuta.Openboard.Desktop";
 static readonly Guid Format=new Guid("9F4C2855-9F79-4B39-A8D0-E1D42DE1D5F3");
 [DllImport("shell32.dll",CharSet=CharSet.Unicode)] internal static extern int SetCurrentProcessExplicitAppUserModelID(string id);
 [DllImport("shell32.dll")] static extern int SHGetPropertyStoreForWindow(IntPtr hwnd,ref Guid iid,out IPropertyStore store);
 [DllImport("user32.dll")] static extern bool EnumWindows(EnumProc proc,IntPtr data);
 [DllImport("user32.dll",CharSet=CharSet.Unicode)] static extern int GetWindowText(IntPtr hwnd,StringBuilder text,int size);
 [DllImport("user32.dll")] static extern uint GetWindowThreadProcessId(IntPtr hwnd,out uint pid);
 delegate bool EnumProc(IntPtr hwnd,IntPtr data);
 [StructLayout(LayoutKind.Sequential)] struct PropertyKey { public Guid fmtid;public uint pid;public PropertyKey(uint p){fmtid=Format;pid=p;} }
 [StructLayout(LayoutKind.Explicit,Size=24)] struct PropVariant { [FieldOffset(0)] public ushort vt;[FieldOffset(8)]public IntPtr text; }
 [ComImport,Guid("886D8EEB-8CF2-4446-8D02-CDBA1DBDCF99"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] interface IPropertyStore {
  uint GetCount();void GetAt(uint index,out PropertyKey key);void GetValue(ref PropertyKey key,out PropVariant value);void SetValue(ref PropertyKey key,ref PropVariant value);void Commit();
 }
 static void Set(IPropertyStore store,uint id,string value){var key=new PropertyKey(id);var v=new PropVariant{vt=31,text=Marshal.StringToCoTaskMemUni(value)};try{store.SetValue(ref key,ref v);}finally{Marshal.FreeCoTaskMem(v.text);}}
 static void Properties(IPropertyStore store,string root){string exe=Path.Combine(root,"Permuta Openboard.exe");Set(store,5,Id);Set(store,2,"\""+exe+"\"");Set(store,3,exe+",0");Set(store,4,"Permuta Openboard");store.Commit();}
 internal static void ApplyToBrowser(string root){
  // Match the dedicated profile before touching a window; unrelated Edge
  // windows and other projects are never changed.
  for(int attempt=0;attempt<25;attempt++){bool found=false;EnumWindows(delegate(IntPtr hwnd,IntPtr unused){var title=new StringBuilder(512);GetWindowText(hwnd,title,title.Capacity);if(!title.ToString().Contains("Permuta Openboard"))return true;uint pid;GetWindowThreadProcessId(hwnd,out pid);try{using(var query=new ManagementObjectSearcher("SELECT CommandLine FROM Win32_Process WHERE ProcessId="+pid)){foreach(ManagementObject p in query.Get()){string command=p["CommandLine"] as string;if(command==null||command.IndexOf(Path.Combine(root,"dados","navegador"),StringComparison.OrdinalIgnoreCase)<0)continue;Guid iid=typeof(IPropertyStore).GUID;IPropertyStore store;if(SHGetPropertyStoreForWindow(hwnd,ref iid,out store)==0){try{Properties(store,root);found=true;}finally{Marshal.ReleaseComObject(store);}}}}}catch{}return true;},IntPtr.Zero);if(found)return;Thread.Sleep(200);}
 }
 [ComImport,Guid("000214F9-0000-0000-C000-000000000046"),InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] interface IShellLink {
  void GetPath([Out,MarshalAs(UnmanagedType.LPWStr)]StringBuilder path,int max,IntPtr find,uint flags);void GetIDList(out IntPtr list);void SetIDList(IntPtr list);void GetDescription([Out,MarshalAs(UnmanagedType.LPWStr)]StringBuilder text,int max);void SetDescription([MarshalAs(UnmanagedType.LPWStr)]string text);void GetWorkingDirectory([Out,MarshalAs(UnmanagedType.LPWStr)]StringBuilder dir,int max);void SetWorkingDirectory([MarshalAs(UnmanagedType.LPWStr)]string dir);void GetArguments([Out,MarshalAs(UnmanagedType.LPWStr)]StringBuilder text,int max);void SetArguments([MarshalAs(UnmanagedType.LPWStr)]string text);void GetHotkey(out short key);void SetHotkey(short key);void GetShowCmd(out int cmd);void SetShowCmd(int cmd);void GetIconLocation([Out,MarshalAs(UnmanagedType.LPWStr)]StringBuilder path,int max,out int index);void SetIconLocation([MarshalAs(UnmanagedType.LPWStr)]string path,int index);void SetRelativePath([MarshalAs(UnmanagedType.LPWStr)]string path,uint reserved);void Resolve(IntPtr hwnd,uint flags);void SetPath([MarshalAs(UnmanagedType.LPWStr)]string path);
 }
 internal static void CreateShortcut(string root){object link=Activator.CreateInstance(Type.GetTypeFromCLSID(new Guid("00021401-0000-0000-C000-000000000046")));try{var shell=(IShellLink)link;shell.SetPath(Path.Combine(root,"Permuta Openboard.exe"));shell.SetWorkingDirectory(root);shell.SetDescription("Permuta Openboard — escrita e geometria");shell.SetIconLocation(Path.Combine(root,"Permuta Openboard.exe"),0);Properties((IPropertyStore)link,root);((System.Runtime.InteropServices.ComTypes.IPersistFile)link).Save(Path.Combine(root,"Fixar Permuta Openboard.lnk"),true);}finally{Marshal.ReleaseComObject(link);}}
}
