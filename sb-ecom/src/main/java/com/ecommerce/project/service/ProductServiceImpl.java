package com.ecommerce.project.service;

import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.model.Category;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import com.ecommerce.project.repositories.CategoryRepository;
import com.ecommerce.project.repositories.ProductRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;


@Service
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ModelMapper modelMapper;

    public ProductServiceImpl(ProductRepository productRepository,
                              CategoryRepository categoryRepository,
                              ModelMapper modelMapper) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.modelMapper = modelMapper;
    }

    @Autowired
    private FileService fileService;

    @Value("${project.image}")
    private String path;




    @Override
    @Transactional
    public ProductDTO addProduct(Long categoryId, ProductDTO productDTO) {


        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));

        // add validation-> check if product already present or not
        boolean isProductNotPresent=true;

        List<Product> products=category.getProducts();
        for (int i=0;i<products.size();i++) {
            if(products.get(i).getProductName().equals(productDTO.getProductName())){
                isProductNotPresent=false;
                break;
            }
        }

        if(isProductNotPresent){
            Product product= modelMapper.map(productDTO,Product.class);
            product.setImage("default.png");
            product.setCategory(category);

            // Prefer BigDecimal to avoid floating-point errors
            BigDecimal price = BigDecimal.valueOf(product.getPrice());
            BigDecimal discountPct = BigDecimal.valueOf(product.getDiscount()).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal specialPrice = price.subtract(price.multiply(discountPct)).setScale(2, RoundingMode.HALF_UP);

            product.setSpecialPrice(specialPrice.doubleValue());

            Product saved = productRepository.save(product);
            return modelMapper.map(saved, ProductDTO.class);
        } else {
            throw new APIException("Product already exists");
        }
    }

    @Override
    public ProductResponse getAllProducts() {
        return null;
    }


    @Override
    public ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortOrderByAndOrder = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortOrderByAndOrder);
        Page<Product> pageProducts = productRepository.findAll(pageDetails);
        List<Product> products=pageProducts.getContent();

        List<ProductDTO> productDTOS = pageProducts.getContent().stream()
                .map(product -> modelMapper.map(product, ProductDTO.class))
                .toList();

        if(pageProducts.isEmpty()){
            throw new APIException("Product not found");
        }

        ProductResponse response = new ProductResponse();
        response.setContent(productDTOS);
        response.setPageNumber(pageProducts.getNumber());
        response.setPageSize(pageProducts.getSize());
        response.setTotalElements(pageProducts.getTotalElements());
        response.setTotalPages(pageProducts.getTotalPages());
        response.setLastPage(pageProducts.isLast());

        return response;
    }

    ProductResponse getAllProducts;



    @Override
    public ProductResponse searchByCategory(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        // 1️⃣ Fetch the category or throw an exception if not found
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));

        Sort sortOrderByAndOrder = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageDetails = PageRequest.of(pageNumber, pageSize, sortOrderByAndOrder);
        Page<Product> pageProducts = productRepository.findByCategoryOrderByPriceAsc(category, pageDetails);
        List<Product> products=pageProducts.getContent();


        // 3️⃣ Convert Product → ProductDTO using ModelMapper
        List<ProductDTO> productDTOs = products.stream()
                .map(product -> modelMapper.map(product, ProductDTO.class))
                .toList();

        if(pageProducts.isEmpty()){
            throw new APIException(category.getCategoryName()+"Category not found");
        }

        // 4️⃣ Wrap the result inside ProductResponse
        ProductResponse productResponse = new ProductResponse();
        productResponse.setContent(productDTOs);
        productResponse.setPageNumber(pageProducts.getNumber());
        productResponse.setPageSize(pageProducts.getSize());
        productResponse.setTotalElements(pageProducts.getTotalElements());
        productResponse.setTotalPages(pageProducts.getTotalPages());
        productResponse.setLastPage(pageProducts.isLast());

        return productResponse;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse searchProductByKeyword(String keyword,
                                                  Integer pageNumber,
                                                  Integer pageSize,
                                                  String sortBy,
                                                  String sortOrder) {

        int page = pageNumber == null ? 0 : Math.max(0, pageNumber);
        int size = pageSize == null ? 10 : Math.min(Math.max(1, pageSize), 100);
        String sortColumn = (sortBy == null || sortBy.isBlank()) ? "productName" : sortBy;

        Sort sort = "asc".equalsIgnoreCase(sortOrder)
                ? Sort.by(sortColumn).ascending()
                : Sort.by(sortColumn).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        // ✅ Only one repository call; no manual % when using Containing
        Page<Product> pageProducts =
                (Page<Product>) productRepository.findByProductNameContainingIgnoreCase(keyword, pageable);

        List<ProductDTO> content = pageProducts.getContent().stream()
                .map(p -> modelMapper.map(p, ProductDTO.class))
                .toList();

        if(pageProducts.isEmpty()){
            throw new APIException("Product not found");
        }

        ProductResponse resp = new ProductResponse();
        resp.setContent(content);
        resp.setPageNumber(pageProducts.getNumber());
        resp.setPageSize(pageProducts.getSize());               // requested size
        resp.setTotalElements(pageProducts.getTotalElements());
        resp.setTotalPages(pageProducts.getTotalPages());
        resp.setLastPage(pageProducts.isLast());
        return resp;
    }


    @Override
    public ProductDTO updateProduct(Long productId, ProductDTO productDTO) {
        //add a validation->check if product is present or not
        // 1️⃣ Fetch the existing product from the database
        Product existingProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        Product product=modelMapper.map(productDTO,Product.class);
        // 2️⃣ Update mutable fields (ignore null values if partial update)
        existingProduct.setProductName(product.getProductName());
        existingProduct.setProductDescription(product.getProductDescription());
        existingProduct.setQuantity(product.getQuantity());
        existingProduct.setDiscount(product.getDiscount());
        existingProduct.setPrice(product.getPrice());
        existingProduct.setSpecialPrice(product.getSpecialPrice());

        // If you support updating category, include this check:
        if (product.getCategory() != null) {
            existingProduct.setCategory(product.getCategory());
        }

        // 3️⃣ Save updated product
        Product updatedProduct = productRepository.save(existingProduct);

        // 4️⃣ Map entity to DTO and return
        return modelMapper.map(updatedProduct, ProductDTO.class);
    }

    @Override
    public ProductDTO deleteProduct(Long productId) {
        Product product= productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        productRepository.delete(product);
        return modelMapper.map(product, ProductDTO.class);
    }

    @Override
    public ProductDTO updateProductImage(Long productId, MultipartFile image) throws IOException {
        //Get product from db
        Product productFromDb=productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        //upload image to server(/img directory)
        //get the file name of uploaded image

        String fileName=fileService.uploadImage(path, image);

        //updating new file name to the product
        productFromDb.setImage(fileName);

        //Save updated product
        Product updatedProduct = productRepository.save(productFromDb);

        //return dto after mapping product to dto
        return modelMapper.map(updatedProduct,ProductDTO.class);
    }
}