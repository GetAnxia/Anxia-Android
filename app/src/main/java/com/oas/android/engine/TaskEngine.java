package com.oas.android.engine;

import android.content.Context;
import com.chaquo.python.*;
import com.chaquo.python.android.AndroidPlatform;
import org.json.*;
import java.io.*;

/** Installs only the audited source pack in app-private storage, never a user's desktop config. */
public final class TaskEngine {
    private static PyObject module;
    private TaskEngine(){}
    public static synchronized PyObject initialize(Context context,PythonHost host)throws Exception{
        File root=new File(context.getFilesDir(),"oas-engine");
        if(!isRuntimeInstalled(root))throw new IllegalStateException("尚未安装脚本，请在设置中保存私库只读 Token，再下载脚本");
        if(!Python.isStarted())Python.start(new AndroidPlatform(context.getApplicationContext()));
        if(module==null)module=Python.getInstance().getModule("android_oas.bootstrap");
        module.callAttr("initialize",root.getAbsolutePath(),host);return module;
    }
    public static boolean isRuntimeInstalled(File root){
        try(InputStream marker=new FileInputStream(new File(root,".source-sha256"));
            InputStream input=new FileInputStream(new File(root,"runtime-manifest.json"))){
            String digest=read(marker).trim();
            JSONObject manifest=new JSONObject(read(input));
            return digest.matches("[a-fA-F0-9]{64}") && digest.equalsIgnoreCase(manifest.optString("archiveSha256"))
                && manifest.getJSONArray("tasks").length()>0
                && new File(root,"script.py").isFile() && new File(root,"module/config/config.py").isFile()
                && new File(root,"tasks").isDirectory();
        }catch(Exception ignored){return false;}
    }
    public static void requestStop(){
        PyObject current=module;
        if(current!=null){
            try{current.callAttr("request_stop");}catch(Throwable ignored){}
        }
    }
    public static void wakeSchedule() {
        PyObject current = module;
        if (current != null) current.callAttr("wake_schedule");
    }
    private static String read(InputStream input)throws IOException{ByteArrayOutputStream output=new ByteArrayOutputStream();byte[] bytes=new byte[16384];int n;while((n=input.read(bytes))!=-1)output.write(bytes,0,n);return output.toString("UTF-8");}
}
