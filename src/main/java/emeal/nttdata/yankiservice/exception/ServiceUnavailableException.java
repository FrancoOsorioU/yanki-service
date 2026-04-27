package emeal.nttdata.yankiservice.exception;

import emeal.nttdata.yankiservice.utils.GlobalConstants;
import org.springframework.http.HttpStatus;

public class ServiceUnavailableException extends BaseException  {
    public ServiceUnavailableException(String serviceName) {
        super(GlobalConstants.MSJ_SERV_UNAV + serviceName, HttpStatus.SERVICE_UNAVAILABLE.value());
    }

}
