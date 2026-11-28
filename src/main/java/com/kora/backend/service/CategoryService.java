package com.kora.backend.service;

import com.kora.backend.dto.request.CreateCategoryRequest;
import com.kora.backend.dto.request.UpdateCategoryRequest;
import com.kora.backend.dto.response.CategoryResponse;
import com.kora.backend.entity.Category;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.exception.NotFoundException;
import com.kora.backend.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

	private final CategoryRepository categoryRepository;

	@Transactional
	public CategoryResponse create(CreateCategoryRequest request) {
		String name = normalizeName(request.name());

		if (categoryRepository.existsByNameIgnoreCase(name)) {
			throw new ConflictException(
					"CATEGORY_ALREADY_EXISTS",
					"A category named '" + name + "' already exists");
		}

		Category category = Category.builder().name(name).build();
		return CategoryResponse.from(categoryRepository.save(category));
	}

	@Transactional(readOnly = true)
	public List<CategoryResponse> list() {
		return categoryRepository.findAllByOrderByNameAsc().stream()
				.map(CategoryResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public CategoryResponse get(String id) {
		return CategoryResponse.from(requireCategory(id));
	}

	@Transactional
	public CategoryResponse update(String id, UpdateCategoryRequest request) {
		Category category = requireCategory(id);
		String name = normalizeName(request.name());

		if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
			throw new ConflictException(
					"CATEGORY_ALREADY_EXISTS",
					"A category named '" + name + "' already exists");
		}

		category.setName(name);
		return CategoryResponse.from(categoryRepository.save(category));
	}

	private Category requireCategory(String id) {
		return categoryRepository.findById(id)
				.orElseThrow(() -> new NotFoundException(
						"CATEGORY_NOT_FOUND",
						"Category '" + id + "' was not found"));
	}

	private String normalizeName(String name) {
		return name.trim();
	}

}
