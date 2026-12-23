package org.junit.jupiter.api;
import java.util.Objects;
public final class Assertions {
  static void f(String m){ throw new AssertionError(m); }
  public static void assertEquals(long a,long b){ if(a!=b) f("expected "+a+" got "+b); }
  public static void assertEquals(long a,long b,String m){ if(a!=b) f(m+": expected "+a+" got "+b); }
  public static void assertEquals(Object a,Object b){ if(!Objects.equals(a,b)) f("expected "+a+" got "+b); }
  public static void assertEquals(Object a,Object b,String m){ if(!Objects.equals(a,b)) f(m+": expected "+a+" got "+b); }
  public static void assertNotEquals(Object a,Object b){ if(Objects.equals(a,b)) f("unexpected "+a); }
  public static void assertNotEquals(Object a,Object b,String m){ if(Objects.equals(a,b)) f(m+": unexpected "+a); }
  public static void assertTrue(boolean c){ if(!c) f("expected true"); }
  public static void assertTrue(boolean c,String m){ if(!c) f(m); }
  public static void assertFalse(boolean c){ if(c) f("expected false"); }
  public static void assertFalse(boolean c,String m){ if(c) f(m); }
  public static void assertNull(Object o){ if(o!=null) f("expected null, got "+o); }
  public static <T extends Throwable> T assertThrows(Class<T> type, Runnable r){ try { r.run(); } catch (Throwable t) { if (type.isInstance(t)) return type.cast(t); f("wrong exception " + t); } f("expected " + type.getSimpleName()); return null; }
  public static void assertNull(Object o,String m){ if(o!=null) f(m+": expected null, got "+o); }
  public static void assertNotNull(Object o){ if(o==null) f("expected not null"); }
  public static void assertNotNull(Object o,String m){ if(o==null) f(m); }
  public static void fail(String m){ f(m); }
}
