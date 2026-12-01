package com.media.transcoder.jobs.model;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Job {
    private final UUID id; private final String originalName; private final String origin; private final String permission;
    private final Path source; private final long sourceSizeBytes; private final Instant createdAt; private volatile Instant updatedAt;
    private final List<String> requestedProfiles;
    private volatile JobStatus status = JobStatus.QUEUED; private volatile String error;
    private volatile int sourceHeight; private volatile double sourceDuration; private volatile String currentProfile;
    private volatile int currentProgress; private volatile boolean cancelRequested; private volatile Process activeProcess;
    private final List<OutputFile> outputs = new ArrayList<>();
    public Job(UUID id,String originalName,String origin,String permission,Path source,long sourceSizeBytes,Instant createdAt,List<String> requestedProfiles) {
        this.id=id;this.originalName=originalName;this.origin=origin;this.permission=permission;this.source=source;this.sourceSizeBytes=sourceSizeBytes;this.createdAt=createdAt;this.updatedAt=createdAt;this.requestedProfiles=List.copyOf(requestedProfiles);
    }
    public UUID getId(){return id;} public String getOriginalName(){return originalName;} public String getOrigin(){return origin;}
    public String getPermission(){return permission;} public Path getSource(){return source;} public Instant getCreatedAt(){return createdAt;}
    public List<String> getRequestedProfiles(){return requestedProfiles;}
    public Instant getUpdatedAt(){return updatedAt;} public JobStatus getStatus(){return status;} public String getError(){return error;}
    public int getSourceHeight(){return sourceHeight;} public double getSourceDuration(){return sourceDuration;}
    public long getSourceSizeBytes(){return sourceSizeBytes;}
    public String getCurrentProfile(){return currentProfile;} public int getCurrentProgress(){return currentProgress;}
    public synchronized List<OutputFile> getOutputs(){return List.copyOf(outputs);}
    public synchronized void status(JobStatus value){status=value;if(value==JobStatus.QUEUED)error=null;updatedAt=Instant.now();}
    public synchronized void fail(String message){status=JobStatus.FAILED;error=message;updatedAt=Instant.now();}
    public synchronized void addOutput(OutputFile file){outputs.add(file);updatedAt=Instant.now();}
    public synchronized void clearOutputs(){outputs.clear();}
    public synchronized void mediaInfo(double duration,int height){sourceDuration=duration;sourceHeight=height;updatedAt=Instant.now();}
    public synchronized void progress(String profile,int value){currentProfile=profile;currentProgress=Math.max(0,Math.min(100,value));updatedAt=Instant.now();}
    public synchronized void activeProcess(Process process){activeProcess=process;}
    public synchronized void requestCancel(){cancelRequested=true;Process process=activeProcess;if(process!=null)process.destroyForcibly();}
    public boolean isCancelRequested(){return cancelRequested;}
    public synchronized void cancelled(){status=JobStatus.CANCELLED;error="Processamento cancelado pelo usuário.";updatedAt=Instant.now();}
}
