//What all info we are storing about the category is managed through this model
package com.ecommerce.project.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
//@AllArgsConstructor
//@NoArgsConstructor
@Entity(name="categories")
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_seq")
        @SequenceGenerator(
                name = "user_seq",
                sequenceName = "user_sequence",
                allocationSize = 1 // ensures no ID gaps in sequence allocation
        )
    //OR
    //@GeneratedValue(strategy = GenerationType.AUTO)
    private Long categoryId;

    @NotBlank
    @Size(min = 5, message="Category name must contain atleast 5 characters")
    private String categoryName;

    @OneToMany(mappedBy="category", cascade = CascadeType.ALL)
    private List<Product> products;


    //To remove Constructors and Getters and Setters we add these 3 annotations @Data //@AllArgsConstructor //@NoArgsConstructor

//    // Constructor
//    public Category(Long categoryId, String categoryName) {
//        this.categoryId = categoryId;
//        this.categoryName = categoryName;
//    }

//    // Getters & Setters
//    public Long getCategoryId() { return categoryId; }
//    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
//
//    public String getCategoryName() { return categoryName; }
//    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
}
