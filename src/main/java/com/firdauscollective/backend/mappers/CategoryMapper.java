package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.category.CategoryResponse;
import com.firdauscollective.backend.models.CategoryModel;
import org.mapstruct.Mapper;

//import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponse toResponse(CategoryModel category);

//    CategorySummaryResponse toSummaryResponse(CategoryModel category);
//
//    List<CategorySummaryResponse> toSummaryResponseList(List<CategoryModel> categories);
}