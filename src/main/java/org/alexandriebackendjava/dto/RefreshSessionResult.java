package org.alexandriebackendjava.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.alexandriebackendjava.entity.Session;
import org.alexandriebackendjava.entity.User;

@Data
@AllArgsConstructor
public class RefreshSessionResult {
    User user ;
    Session session ;
}
