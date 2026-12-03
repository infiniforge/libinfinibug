package org.infiniforge.bug;
import java.net.URI;
public record Repository(String owner, String name) {
    public Repository {
        if (owner == null || !owner.matches("[A-Za-z0-9][A-Za-z0-9-]{0,38}") || name == null ||
            !name.matches("[A-Za-z0-9_.-]{1,100}") || name.equals(".") || name.equals(".."))
            throw new IllegalArgumentException("Invalid GitHub repository");
    }
    public static Repository parse(String value) {
        String[] fields=value.split("/",-1);
        if(fields.length!=2)throw new IllegalArgumentException("Use owner/repository");
        return new Repository(fields[0],fields[1]);
    }
    public String fullName(){return owner+"/"+name;}
    public URI issues(){return URI.create("https://github.com/"+fullName()+"/issues");}
}
