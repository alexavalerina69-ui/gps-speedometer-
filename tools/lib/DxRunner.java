import java.lang.reflect.Method;
public class DxRunner {
    public static void main(String[] args) throws Exception {
        Class<?> c = Class.forName("com.android.dx.command.Main");
        Method m = c.getDeclaredMethod("main", String[].class);
        m.setAccessible(true);
        Object r = m.invoke(null, (Object) args);
        System.out.println("dx exit=" + r);
    }
}
