package com.media.transcoder.jobs.service;

import com.media.transcoder.integration.ffmpeg.FfmpegService;
import com.media.transcoder.jobs.model.Job;
import com.media.transcoder.jobs.model.JobStatus;
import com.media.transcoder.jobs.repository.JobRepository;
import com.media.transcoder.shared.ApiException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class JobQueue implements AutoCloseable {
    private final ThreadPoolExecutor executor; private final FfmpegService ffmpeg; private final JobRepository jobs;
    public JobQueue(int capacity,int workers,FfmpegService ffmpeg,JobRepository jobs){this.ffmpeg=ffmpeg;this.jobs=jobs;this.executor=new ThreadPoolExecutor(workers,workers,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(capacity),r->{Thread t=new Thread(r,"video-worker");t.setDaemon(true);return t;},new ThreadPoolExecutor.AbortPolicy());}
    public void submit(Job job){try{executor.execute(()->process(job));}catch(java.util.concurrent.RejectedExecutionException e){throw new ApiException(429,"Fila cheia.");}}
    private void process(Job job){job.status(JobStatus.PROCESSING);try{ffmpeg.convert(job);if(job.isCancelRequested())job.cancelled();else job.status(JobStatus.COMPLETED);}catch(FfmpegService.CancellationException e){job.cancelled();}catch(Exception e){if(job.isCancelRequested())job.cancelled();else job.fail(safeMessage(e));}finally{jobs.save(job);}}
    public boolean cancel(java.util.UUID id){var job=jobs.find(id).orElseThrow(()->new ApiException(404,"Job não encontrado."));if(job.getStatus()!=JobStatus.QUEUED&&job.getStatus()!=JobStatus.PROCESSING)throw new ApiException(409,"Este job não pode mais ser cancelado.");job.requestCancel();if(job.getStatus()==JobStatus.QUEUED)job.cancelled();jobs.save(job);return true;}
    private String safeMessage(Exception e){
        if(e instanceof ApiException apiException)return apiException.getMessage();
        System.err.println("Falha interna no processamento do job: "+e.getClass().getSimpleName());
        return "Falha ao executar as ferramentas de mídia configuradas.";
    }
    public int queued(){return executor.getQueue().size();} public int capacity(){return executor.getQueue().size()+executor.getQueue().remainingCapacity();}
    @Override public void close(){executor.shutdown();try{if(!executor.awaitTermination(10,TimeUnit.SECONDS))executor.shutdownNow();}catch(InterruptedException e){executor.shutdownNow();Thread.currentThread().interrupt();}}
}
