package falag.youssef.query.dto;

import java.util.List;

public record AccountStatement(AccountView account, List<OperationView> operations) {}
