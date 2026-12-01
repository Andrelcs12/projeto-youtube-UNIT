package com.media.transcoder.jobs.controller;

import com.media.transcoder.jobs.service.JobQueue;
import com.media.transcoder.jobs.repository.JobRepository;
import com.media.transcoder.upload.repository.UploadStorage;
import com.media.transcoder.jobs.model.JobStatus;
import com.media.transcoder.shared.ApiException;
import com.media.transcoder.shared.HttpSupport;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;

public final class JobActionController {
    private final JobQueue queue; private final JobRepository jobs; private final UploadStorage storage;
    public JobActionController(JobQueue queue,JobRepository jobs,UploadStorage storage){this.queue=queue;this.jobs=jobs;this.storage=storage;}
    public void cancel(HttpExchange exchange)throws IOException{
        if(!exchange.getRequestMethod().equals("POST")){exchange.getResponseHeaders().set("Allow","POST");HttpSupport.error(exchange,405,"Método não permitido.");return;}
        try{String value=HttpSupport.pathId(exchange,"/jobs/","/cancelar");queue.cancel(UUID.fromString(value));HttpSupport.sendJson(exchange,202,Map.of("message","Cancelamento solicitado."));}
        catch(ApiException e){HttpSupport.error(exchange,e.status(),e.getMessage());}
        catch(IllegalArgumentException e){HttpSupport.error(exchange,400,"ID do job inválido.");}
    }
    public void delete(HttpExchange exchange)throws IOException{
        if(!exchange.getRequestMethod().equals("DELETE")){exchange.getResponseHeaders().set("Allow","DELETE");HttpSupport.error(exchange,405,"Método não permitido.");return;}
        try{UUID id=UUID.fromString(HttpSupport.pathId(exchange,"/jobs/",""));var job=jobs.find(id).orElseThrow(()->new ApiException(404,"Job não encontrado."));if(job.getStatus()==JobStatus.QUEUED||job.getStatus()==JobStatus.PROCESSING)throw new ApiException(409,"Cancele o processamento antes de excluir este job.");storage.delete(id);jobs.delete(id);HttpSupport.sendJson(exchange,200,Map.of("message","Job excluído."));}catch(ApiException e){HttpSupport.error(exchange,e.status(),e.getMessage());}catch(IllegalArgumentException e){HttpSupport.error(exchange,400,"ID do job inválido.");}
    }
}
