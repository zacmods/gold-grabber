import java.lang.reflect.*;
public class RunTests { public static void main(String[] a) throws Exception {
  int fail=0, pass=0;
  for (String cn : a) { Class<?> c = Class.forName(cn);
    for (Method m : c.getDeclaredMethods()) if (m.isAnnotationPresent(org.junit.jupiter.api.Test.class)) {
      Object o; Constructor<?> k=c.getDeclaredConstructor(); k.setAccessible(true); o=k.newInstance(); m.setAccessible(true);
      try { m.invoke(o); pass++; System.out.println("PASS "+m.getName()); }
      catch (InvocationTargetException e) { fail++; System.out.println("FAIL "+m.getName()+"\n   "+e.getCause()); }
    }}
  System.out.println(pass+" passed, "+fail+" failed"); System.exit(fail==0?0:1);
}}
