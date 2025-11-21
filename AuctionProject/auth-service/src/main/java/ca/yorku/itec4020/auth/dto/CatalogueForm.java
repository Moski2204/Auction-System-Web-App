package ca.yorku.itec4020.auth.dto;

import java.util.List;

public class CatalogueForm {
    private String keyword;
    private List<CatalogueItemView> items;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public List<CatalogueItemView> getItems() {
        return items;
    }

    public void setItems(List<CatalogueItemView> items) {
        this.items = items;
    }
}

