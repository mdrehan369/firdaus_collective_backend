package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.category.CategoryResponse;
import com.firdauscollective.backend.dtos.subcategory.SubCategoryResponse;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import org.mapstruct.Mapper;

//import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponse toResponse(CategoryModel category);
    SubCategoryResponse toResponse(SubCategoryModel subCategory);

//    CategorySummaryResponse toSummaryResponse(CategoryModel category);
//
//    List<CategorySummaryResponse> toSummaryResponseList(List<CategoryModel> categories);
}