const test=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path'),os=require('node:os'),{spawnSync}=require('node:child_process');
test('native recognizer accepts natural stagger/jitter and rejects pan, pinch, long hold and three fingers',()=>{
 const dir=fs.mkdtempSync(path.join(os.tmpdir(),'permuta-finger-'));
 const home=process.env.JAVA_HOME||'C:/Program Files/JetBrains/PyCharm 2025.3.3/jbr',bin=n=>fs.existsSync(path.join(home,'bin',n+(process.platform==='win32'?'.exe':'')))?path.join(home,'bin',n+(process.platform==='win32'?'.exe':'')):n;
 const source=`import org.permuta.openboard.TwoFingerTap;
public class FingerCheck {
 static TwoFingerTap tap; static float[] out; static int fired;
 static void reset(){tap=new TwoFingerTap();out=null;fired=0;}
 static void e(int a,int id,long t,int[] ids,float[] x,float[] y){float[] value=tap.update(a,id,ids,x,y,t,1);if(value!=null){out=value;fired++;}}
 static void one(int a,int id,long t,float x){e(a,id,t,new int[]{id},new float[]{x},new float[]{100});}
 static void two(int a,int id,long t,float x,float y){e(a,id,t,new int[]{7,12},new float[]{x,y},new float[]{100,100});}
 static void expect(boolean ok,String name){if((fired==1)!=ok)throw new AssertionError(name+" fired="+fired);}
 public static void main(String[] args){
  reset();one(0,7,1000,100);two(5,12,1050,100,200);two(6,7,1180,105,204);one(1,12,1210,204);expect(true,"ordinary");
  reset();one(0,7,1000,100);two(5,12,1280,110,200);two(2,-1,1400,120,215);two(6,12,1550,120,215);one(1,7,1630,120);expect(true,"stagger and drift");
  reset();two(5,12,1000,100,200);two(6,7,1100,100,200);one(1,12,1150,200);expect(true,"coalesced initial pair");
  reset();one(0,7,1000,100);two(5,12,1100,100,200);two(6,7,1400,100,200);one(1,12,1651,200);expect(false,"long hold");
  reset();one(0,7,1000,100);two(5,12,1301,100,200);two(6,7,1400,100,200);one(1,12,1450,200);expect(false,"separate touches");
  reset();one(0,7,1000,100);two(5,12,1050,100,200);two(2,-1,1100,145,245);two(6,7,1150,145,245);one(1,12,1200,245);expect(false,"pan");
  reset();one(0,7,1000,100);two(5,12,1050,100,200);two(2,-1,1100,80,220);two(6,7,1150,80,220);one(1,12,1200,220);expect(false,"pinch");
  reset();one(0,7,1000,100);two(5,12,1050,100,200);e(5,19,1070,new int[]{7,12,19},new float[]{100,200,300},new float[]{100,100,100});two(6,7,1150,100,200);one(1,12,1200,200);expect(false,"third finger");
  reset();one(0,7,1000,100);one(1,7,1100,100);expect(false,"one finger");
  reset();one(0,7,1000,100);two(5,12,1050,100,200);two(3,-1,1100,100,200);one(1,12,1200,200);expect(false,"cancel");
  reset();one(0,7,1000,100);two(5,12,1050,100,400);two(2,-1,1100,90,410);two(6,7,1150,90,410);one(1,12,1200,410);expect(false,"small intentional pinch");
  System.out.println("PASS native finger sequences");
 }
}`;
 fs.writeFileSync(path.join(dir,'FingerCheck.java'),source);
 const compile=spawnSync(bin('javac'),['-encoding','UTF-8','-d',dir,path.resolve(__dirname,'../Android/src/org/permuta/openboard/TwoFingerTap.java'),path.join(dir,'FingerCheck.java')],{encoding:'utf8'});assert.equal(compile.status,0,compile.stderr||compile.error?.message);
 const result=spawnSync(bin('java'),['-cp',dir,'FingerCheck'],{encoding:'utf8'});assert.equal(result.status,0,result.stderr||result.error?.message);assert.match(result.stdout,/PASS native/);
});
