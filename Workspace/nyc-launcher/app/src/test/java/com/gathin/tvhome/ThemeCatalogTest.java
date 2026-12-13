package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class ThemeCatalogTest {
 @Test public void libraryIdsAreAllowed() { for (String s : new String[]{"NYC-After-Dark","aerial","cinematic","default","dock-glass","glass","minimal","nature-calm"}) assertTrue(ThemeCatalog.allowed(s)); }
 @Test public void pathsAndUnknownNamesAreRejected() { for (String s : new String[]{"../default","/tmp","aerial/..","unknown","",null}) assertFalse(ThemeCatalog.allowed(s)); }
}
