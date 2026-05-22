package com.team33.financetracker.transaction.model;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.util.HashSet;
import java.util.Set;

@Node(primaryLabel = "User", labels = {"UserNode"})
public class UserNode {

    @Id
    @Property("userId")
    private Long userId;

    private String name;

    private String currencyPreference;

    @Relationship(type = "SPENT_ON", direction = Relationship.Direction.OUTGOING)
    private Set<SpentOn> spentOn = new HashSet<>();

    public UserNode() {}

    public UserNode(Long userId, String name, String currencyPreference) {
        this.userId = userId;
        this.name = name;
        this.currencyPreference = currencyPreference;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCurrencyPreference() { return currencyPreference; }
    public void setCurrencyPreference(String currencyPreference) { this.currencyPreference = currencyPreference; }

    public Set<SpentOn> getSpentOn() { return spentOn; }
    public void setSpentOn(Set<SpentOn> spentOn) { this.spentOn = spentOn; }
}
