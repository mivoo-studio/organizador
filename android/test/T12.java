import com.mivoo.organizador.*;
import java.io.*; import java.util.*;
public class T12 {
  public static void main(String[] a) throws Exception {
    File d = new File(a[0]), o = new File(a[1]); o.mkdirs();
    for (File f : d.listFiles()) if (Metadados.podeLimpar(f.getName())) for (int k : new int[] {1, 2, 4, 7}) { File p = new File(o, k + "-" + f.getName()); p.delete(); Metadados.copiaLimpa(f, p, k); }
    if (a.length > 2) { File p = new File(o, "7-real.mp4"); p.delete(); System.out.println(Metadados.lerMp4(new File(a[2]))); Metadados.copiaLimpa(new File(a[2]), p, 7); System.out.println(Metadados.lerMp4(p)); }
  }
}
