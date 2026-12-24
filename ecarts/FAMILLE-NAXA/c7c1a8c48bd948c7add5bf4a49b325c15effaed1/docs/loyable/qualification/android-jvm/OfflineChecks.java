import cm.naxa.loyable.*;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Collections;
public class OfflineChecks {
 final OfflineSummaryCodec codec=OfflineSummaryCodec.INSTANCE;
 final long now=100000000L;
 final String phrase="fixture local access";
 NativeSession session(String role,long expiry,boolean change) {
  return new NativeSession("member","org",role,expiry,"fixture",null,"device",change,true,true,true,Collections.emptyList());
 }
 JSONObject data(String balances) throws Exception {
  return new JSONObject("{\"sites\":[{\"name\":\"PRIVATE_SITE\"}],\"leases\":[],\"units\":[],\"dues\":"+balances+"}");
 }
 JSONObject summary() throws Exception {
  return codec.project(data("[{\"balance\":10000},{\"balance\":\"15000\"}]"),session("owner",now+3600000,false),now);
 }
 @Test public void minimalCopy() throws Exception {
  JSONObject copy=summary();
  assertEquals(25000L,copy.getLong("balance"));
  assertEquals(2,copy.getInt("dues"));
  assertFalse(copy.toString().contains("PRIVATE_SITE"));
  assertEquals(now+3600000,copy.getLong("expires"));
 }
 @Test public void oneDayCap() throws Exception {
  assertEquals(now+86400000,codec.project(data("[]"),session("owner",Long.MAX_VALUE,false),now).getLong("expires"));
 }
 @Test public void sessionGuards() {
  for(NativeSession s:new NativeSession[]{session("tenant",now+1,false),session("owner",now,false),session("owner",now+1,true)})
   assertThrows(IllegalArgumentException.class,()->codec.project(data("[]"),s,now));
 }
 @Test public void negativeBalance() {
  assertThrows(IllegalArgumentException.class,()->codec.project(data("[{\"balance\":-1}]"),session("owner",now+1,false),now));
 }
 @Test public void overflow() {
  assertThrows(ArithmeticException.class,()->codec.project(data("[{\"balance\":9223372036854775807},{\"balance\":1}]"),session("owner",now+1,false),now));
 }
 @Test public void unexpectedFields() {
  assertThrows(IllegalArgumentException.class,()->codec.seal(summary().put("private","private"),phrase,now));
 }
 @Test public void restoreAndExpire() throws Exception {
  String raw=codec.seal(summary(),phrase,now);
  assertFalse(raw.contains("balance"));
  assertEquals(25000L,codec.open(raw,phrase,now+1).getLong("balance"));
  assertThrows(IllegalArgumentException.class,()->codec.open(raw,phrase,now+3600000));
 }
}
