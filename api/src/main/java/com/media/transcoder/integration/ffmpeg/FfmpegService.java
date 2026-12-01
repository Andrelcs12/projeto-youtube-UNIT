package com.media.transcoder.integration.ffmpeg;

import com.media.transcoder.jobs.model.Job;
import com.media.transcoder.jobs.model.OutputFile;
import com.media.transcoder.shared.ApiException;
import com.media.transcoder.shared.AppConfig;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class FfmpegService {
    private final AppConfig config;
    public FfmpegService(AppConfig config){this.config=config;}
    public void convert(Job job) throws Exception {
        MediaInfo media=probe(job);createCover(job);
        if(media.height()>config.maxInputHeight()) throw new ApiException(422,"A resolução de origem excede o limite de "+config.maxInputHeight()+"p.");
        for(String profile:job.getRequestedProfiles()) if(profileHeight(profile)>media.height()) throw new ApiException(422,"O perfil "+profile+" é maior que a resolução do vídeo de origem.");
        Path outputDir=job.getSource().getParent();
        try {
            for(String profile:job.getRequestedProfiles()) {
                if(job.isCancelRequested()) throw new CancellationException();
                int height=profileHeight(profile);
                if(height>media.height()) throw new ApiException(422,"O perfil "+profile+" é maior que a resolução do vídeo de origem.");
                convertProfile(job,outputDir,profile,height,media.duration());
            }
        } catch (CancellationException e) { throw e;
        } catch (Exception error) {
            for(OutputFile output:job.getOutputs()) Files.deleteIfExists(output.path()); job.clearOutputs(); throw error;
        }
    }
    private int profileHeight(String profile){return profile.equalsIgnoreCase("4K")?2160:Integer.parseInt(profile.replace("p",""));}
    private void createCover(Job job)throws Exception{
        Path cover=job.getSource().getParent().resolve("capa.jpg");
        Process process=new ProcessBuilder(config.ffmpeg(),"-nostdin","-hide_banner","-loglevel","error","-y","-ss","0.5","-i",job.getSource().toString(),"-frames:v","1","-vf","scale=640:-2","-q:v","3",cover.toString()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        job.activeProcess(process);if(!process.waitFor(30,TimeUnit.SECONDS)){process.destroyForcibly();return;}job.activeProcess(null);
        if(process.exitValue()!=0||!Files.exists(cover)||Files.size(cover)==0)Files.deleteIfExists(cover);
    }
    private MediaInfo probe(Job job)throws Exception{
        Process process=start(job,"-v","error","-select_streams","v:0","-show_entries","format=duration:stream=height","-of","default=noprint_wrappers=1:nokey=0",job.getSource().toString());
        String result=new String(process.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        if(!process.waitFor(15,TimeUnit.SECONDS)||process.exitValue()!=0)throw new ApiException(422,"Não foi possível ler os metadados do vídeo.");
        double duration=-1;int height=-1;for(String line:result.split("\\R")){String[] pair=line.split("=",2);if(pair.length!=2)continue;if(pair[0].equals("duration"))try{duration=Double.parseDouble(pair[1]);}catch(NumberFormatException ignored){}if(pair[0].equals("height"))try{height=Integer.parseInt(pair[1]);}catch(NumberFormatException ignored){}}
        if(!Double.isFinite(duration)||duration<=0||height<=0)throw new ApiException(422,"Não foi possível identificar duração e resolução do vídeo.");
        if(duration>config.maxVideoSeconds())throw new ApiException(422,"O vídeo excede o limite de "+config.maxVideoSeconds()+" segundos.");
        job.mediaInfo(duration,height);return new MediaInfo(duration,height);
    }
    private void convertProfile(Job job,Path folder,String profile,int height,double duration)throws Exception{
        Path output=folder.resolve(profile+".mp4");job.progress(profile,0);
        Process process=start(job,"-nostdin","-hide_banner","-loglevel","error","-progress","pipe:1","-y","-i",job.getSource().toString(),"-vf","scale=-2:"+height,"-c:v","libx264","-preset","veryfast","-crf","24","-c:a","aac","-movflags","+faststart","-t",Integer.toString(config.maxVideoSeconds()),output.toString());
        try(var input=process.getInputStream()) { StringBuilder line=new StringBuilder(); int value; while((value=input.read())!=-1){ if(value=='\n'){updateProgress(job,line.toString(),duration);line.setLength(0);} else if(value!='\r') line.append((char)value); if(job.isCancelRequested()){process.destroyForcibly();throw new CancellationException();} } }
        if(!process.waitFor(2,TimeUnit.MINUTES)){process.destroyForcibly();Files.deleteIfExists(output);throw new ApiException(422,"O tempo limite da conversão foi excedido.");}
        job.activeProcess(null);if(job.isCancelRequested())throw new CancellationException();
        if(process.exitValue()!=0||!Files.exists(output)||Files.size(output)==0)throw new ApiException(422,"O FFmpeg não conseguiu gerar o perfil "+profile+".");
        job.progress(profile,100);job.addOutput(new OutputFile(UUID.randomUUID(),job.getId(),profile,output.getFileName().toString(),output,Files.size(output),Instant.now()));
    }
    private void updateProgress(Job job,String line,double duration){if(line.startsWith("out_time_us="))try{long micros=Long.parseLong(line.substring(12));job.progress(job.getCurrentProfile(),(int)Math.min(99,Math.round(micros/1_000_000d/duration*100)));}catch(NumberFormatException ignored){}}
    private Process start(Job job,String...args)throws IOException{var command=new java.util.ArrayList<String>();command.add(config.ffmpeg());command.addAll(java.util.List.of(args));if(args.length>0&&args[0].equals("-v"))command.set(0,config.ffprobe());Process process=new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();job.activeProcess(process);return process;}
    private record MediaInfo(double duration,int height){}
    public static class CancellationException extends Exception { }
}
