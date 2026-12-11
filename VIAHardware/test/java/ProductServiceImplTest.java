import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import viahardware.grpc.*;
import viahardware.server.data.ProductRepository;
import viahardware.server.exception.NotFoundException;
import viahardware.server.service.ProductServiceImpl;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceImplTest {

    private ProductRepository products;
    private ProductServiceImpl service;
    private StreamObserver<CategoryList> categoryObserver;
    private StreamObserver<ProductList> productListObserver;
    private StreamObserver<Product> productObserver;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        service = new ProductServiceImpl(products);

        categoryObserver = mock(StreamObserver.class);
        productListObserver = mock(StreamObserver.class);
        productObserver = mock(StreamObserver.class);
    }

    @Test
    void getCategories_returns_categories_and_completes() {
        List<Category> categories = List.of(
            Category.newBuilder().setId(1).setName("Laptops").build(),
            Category.newBuilder().setId(2).setName("Phones").build()
        );

        when(products.findCategories()).thenReturn(categories);

        service.getCategories(
            GetCategoriesRequest.newBuilder().build(),
            categoryObserver
        );

        verify(categoryObserver).onNext(
            CategoryList.newBuilder()
                .addAllCategories(categories)
                .build()
        );
        verify(categoryObserver).onCompleted();
    }

    @Test
    void getProducts_returns_products_for_category_and_completes() {
        int categoryId = 1;

        List<Product> productList = List.of(
            Product.newBuilder().setId(10).build(),
            Product.newBuilder().setId(11).build()
        );

        when(products.findAll(categoryId)).thenReturn(productList);

        service.getProducts(
            GetProductsRequest.newBuilder()
                .setCategoryId(categoryId)
                .build(),
            productListObserver
        );

        verify(products).findAll(categoryId);
        verify(productListObserver).onNext(
            ProductList.newBuilder()
                .addAllProducts(productList)
                .build()
        );
        verify(productListObserver).onCompleted();
    }

    @Test
    void getProduct_returns_product_and_completes() {
        Product product = Product.newBuilder()
            .setId(10)
            .build();

        when(products.findById(10)).thenReturn(Optional.of(product));

        service.getProduct(
            GetProductRequest.newBuilder().setId(10).build(),
            productObserver
        );

        verify(productObserver).onNext(product);
        verify(productObserver).onCompleted();
    }

    @Test
    void getProduct_throws_exception_when_product_does_not_exist() {
        when(products.findById(99)).thenReturn(Optional.empty());

        GetProductRequest request = GetProductRequest.newBuilder()
            .setId(99)
            .build();

        assertThrows(
            NotFoundException.class,
            () -> service.getProduct(request, productObserver)
        );

        verify(productObserver, never()).onNext(any());
        verify(productObserver, never()).onCompleted();
    }
}
