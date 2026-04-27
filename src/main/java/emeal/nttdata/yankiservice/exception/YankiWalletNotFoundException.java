package emeal.nttdata.yankiservice.exception;

import emeal.nttdata.yankiservice.utils.GlobalConstants;
import org.springframework.http.HttpStatus;

public class YankiWalletNotFoundException extends BaseException {
    public YankiWalletNotFoundException(String id) {
        super(GlobalConstants.MSJ_NOEXISTE_WALLET + id, HttpStatus.NOT_FOUND.value());
    }
}
