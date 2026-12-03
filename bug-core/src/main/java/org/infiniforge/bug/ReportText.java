package org.infiniforge.bug;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
public final class ReportText {
    private ReportText(){}
    private static final Pattern TOKENS=Pattern.compile("(?i)(?:gh[pousr]_[A-Za-z0-9_]+|github_pat_[A-Za-z0-9_]+|Bearer\\s+[A-Za-z0-9._~+/=-]+)");
    private static final Pattern FIELDS=Pattern.compile("(?i)((?:access[_-]?token|refresh[_-]?token|device[_-]?code|user[_-]?code|client[_-]?secret|token|secret|signature|password|passwd|authorization|cookie|private[_-]?key|api[_-]?key)\\s*[\\\"']?\\s*[:=]\\s*[\\\"']?)([^\\s,\\\"'}]+)");
    private static final Pattern LOCATIONS=Pattern.compile("(?i)\\b(?:sftp|ftp|ftps|smb|webdav|webdavs|content|archive)://[^\\s\\\"<>]+",Pattern.MULTILINE);
    private static final Pattern USERINFO=Pattern.compile("(https?://)[^/@\\s]+@",Pattern.CASE_INSENSITIVE);
    public static String redact(String text){
        if(text==null)return "";
        String value=text.replace("\\/","/").replaceAll("(?s)-----BEGIN [^-]*PRIVATE KEY-----.*?-----END [^-]*PRIVATE KEY-----","[private key redacted]");
        value=TOKENS.matcher(value).replaceAll("[credential redacted]");
        value=FIELDS.matcher(value).replaceAll("$1[redacted]");
        value=USERINFO.matcher(value).replaceAll("$1[redacted]@");
        return LOCATIONS.matcher(value).replaceAll("[storage location redacted]");
    }
    /** Keep the newest complete UTF-8 suffix; never head-truncate a log tail. */
    public static String tail(String text,int bytes){
        if(bytes<0)throw new IllegalArgumentException("Negative log limit");
        byte[] data=redact(text).getBytes(StandardCharsets.UTF_8);
        if(data.length<=bytes)return new String(data,StandardCharsets.UTF_8);
        String prefix="[earlier text omitted]\n";
        if(bytes<prefix.length())return prefix.substring(0,bytes);
        int start=data.length-(bytes-prefix.length());
        while(start<data.length && (data[start]&0xc0)==0x80)start++;
        return prefix+new String(data,start,data.length-start,StandardCharsets.UTF_8);
    }
    public static String marker(String id){
        if(!java.util.UUID.fromString(id).toString().equals(id))throw new IllegalArgumentException("Invalid report ID");
        return "<!-- infinibug:"+id+" -->";
    }
}
