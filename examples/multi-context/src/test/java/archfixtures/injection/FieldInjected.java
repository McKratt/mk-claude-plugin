package archfixtures.injection;

import org.springframework.beans.factory.annotation.Autowired;

public class FieldInjected {

    @Autowired
    Runnable dependency;
}
