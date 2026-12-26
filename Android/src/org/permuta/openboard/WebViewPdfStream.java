package org.permuta.openboard;
import java.io.FilterInputStream;
import java.io.InputStream;
import java.io.IOException;
/** WebView seeks the source itself; the response body must still stop at Range.end. */
public final class WebViewPdfStream extends FilterInputStream {
    private long remaining;
    public WebViewPdfStream(InputStream input,long count){super(input);if(count<0)throw new IllegalArgumentException();remaining=count;}
    @Override public int read()throws IOException{if(remaining==0)return -1;int value=in.read();if(value>=0)remaining--;return value;}
    @Override public int read(byte[] buffer,int offset,int length)throws IOException{if(length==0)return 0;if(remaining==0)return -1;int count=in.read(buffer,offset,(int)Math.min(remaining,length));if(count>0)remaining-=count;return count;}
    // Seeking is transport positioning, not bytes delivered in this response.
    @Override public long skip(long count)throws IOException{return in.skip(count);}
}
