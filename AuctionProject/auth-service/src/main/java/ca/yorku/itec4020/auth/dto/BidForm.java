package ca.yorku.itec4020.auth.dto;

import jakarta.validation.constraints.Min;

public class BidForm {
    @Min(1)
    private int amount;

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }
}

