package com.team33.financetracker.transaction.model;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

@Node(primaryLabel = "Category", labels = {"CategoryNode"})
public class CategoryNode {

    @Id
    @Property("name")
    private String name;

    private String categoryType;

    public CategoryNode() {}

    public CategoryNode(String name, String categoryType) {
        this.name = name;
        this.categoryType = categoryType;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategoryType() { return categoryType; }
    public void setCategoryType(String categoryType) { this.categoryType = categoryType; }
}
