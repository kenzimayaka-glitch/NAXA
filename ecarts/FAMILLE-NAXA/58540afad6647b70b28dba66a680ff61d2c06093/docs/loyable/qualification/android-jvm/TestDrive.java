import org.junit.runner.*;
import org.junit.runners.*;
import org.junit.internal.TextListener;
class TestDrive{
 public static void main(String[] a)throws Exception{
 JUnitCore j=new JUnitCore();j.addListener(new TextListener(System.out));
 Result r=j.run(new BlockJUnit4ClassRunner(Class.forName("cm.naxa.loyable.OwnerDriveInstrumentedTest")));
 if(!r.wasSuccessful()||r.getRunCount()!=8)System.exit(1);
 }}
