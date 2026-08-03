package com.jsp.ecommerce.service;

import java.io.IOException;
import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import com.jsp.ecommerce.dto.ProductDto;
import com.jsp.ecommerce.dto.Status;
import com.jsp.ecommerce.dto.UserDto;
import com.jsp.ecommerce.entity.Merchant;
import com.jsp.ecommerce.entity.Product;
import com.jsp.ecommerce.helper.AES;
import com.jsp.ecommerce.helper.CloudinaryHelper;
import com.jsp.ecommerce.helper.EmailSender;
import com.jsp.ecommerce.repository.AdminRepository;
import com.jsp.ecommerce.repository.CustomerRepository;
import com.jsp.ecommerce.repository.MerchantRepository;
import com.jsp.ecommerce.repository.ProductRepository;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Service
public class MerchantServiceImpl implements MerchantService {

    @Autowired
    AdminRepository adminRepository;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    MerchantRepository merchantRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    CloudinaryHelper cloudinaryHelper;

    @Autowired
    EmailSender emailSender;

    // ================= REGISTER PAGE =================
    @Override
    public String register(UserDto userDto, Model model) {
        model.addAttribute("userDto", userDto);
        return "merchant-register";
    }

    // ================= REGISTER LOGIC =================
    @Override
    public String register(UserDto userDto, BindingResult result, HttpSession session) {

        if (!userDto.getPassword().equals(userDto.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "error.confirmPassword",
                    "* Password and Confirm password not matching");
        }

        if (adminRepository.existsByEmail(userDto.getEmail())
                || customerRepository.existsByEmail(userDto.getEmail())
                || merchantRepository.existsByEmail(userDto.getEmail())) {

            result.rejectValue("email", "error.email", "* Email Already Exists");
        }

        if (result.hasErrors()) {
            return "merchant-register";
        }

        // ✅ FIXED OTP
        int otp = 100000 + new Random().nextInt(900000);

        emailSender.sendEmail(userDto, otp);

        session.setAttribute("otp", otp);
        session.setAttribute("userDto", userDto);
        session.setAttribute("pass", "OTP Sent Successfully");

        return "redirect:/merchant/otp";
    }

    // ================= OTP VERIFY =================
    @Override
    public String sumbitOtp(int otp, HttpSession session) {

        Integer generatedOtp = (Integer) session.getAttribute("otp");

        if (generatedOtp != null && generatedOtp.equals(otp)) {

            UserDto dto = (UserDto) session.getAttribute("userDto");

            Merchant merchant = new Merchant();
            merchant.setEmail(dto.getEmail());
            merchant.setName(dto.getName());
            merchant.setPassword(AES.encrypt(dto.getPassword()));

            merchantRepository.save(merchant);

            session.setAttribute("pass", "Account Created Successfully");

            session.removeAttribute("otp");
            session.removeAttribute("userDto");

            return "redirect:/";

        } else {
            session.setAttribute("fail", "OTP Mismatch");
            return "redirect:/merchant/otp";
        }
    }

    // ================= HOME =================
    @Override
    public String loadHome(HttpSession session) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {
            return "merchant-home";
        }

        session.setAttribute("fail", "Invalid Session, First Login to Access");
        return "redirect:/login";
    }

    // ================= ADD PRODUCT PAGE =================
    @Override
    public String loadAddProduct(ProductDto productDto, Model model, HttpSession session) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {
            model.addAttribute("productDto", productDto);
            return "add-product";
        }

        session.setAttribute("fail", "Invalid Session");
        return "redirect:/login";
    }

    // ================= ADD PRODUCT =================
    @Override
    public String addProduct(@Valid ProductDto productDto, BindingResult result, HttpSession session) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {

            if (productDto.getImage() == null || productDto.getImage().isEmpty()) {
                result.rejectValue("image", "error.image", "* Select One Image");
            }

            if (result.hasErrors()) {
                return "add-product";
            }

            Product product = new Product();
            product.setName(productDto.getName());
            product.setDescription(productDto.getDescription());
            product.setCategory(productDto.getCategory());
            product.setStock(productDto.getStock());
            product.setPrice(productDto.getPrice());
            product.setImageUrl(cloudinaryHelper.saveImage(productDto.getImage()));
            product.setMerchant(merchant);
            product.setStatus(Status.PENDING);

            productRepository.save(product);

            session.setAttribute("pass", "Product Added Successfully");
            return "redirect:/merchant/home";
        }

        session.setAttribute("fail", "Invalid Session");
        return "redirect:/login";
    }

    // ================= MANAGE PRODUCTS =================
    @Override
    public String manageProducts(HttpSession session, Model model) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {

            List<Product> products = productRepository.findByMerchant_id(merchant.getId());

            if (products.isEmpty()) {
                session.setAttribute("fail", "No Products Added Yet");
                return "redirect:/merchant/home";
            }

            model.addAttribute("products", products);
            return "manage-products";
        }

        session.setAttribute("fail", "Invalid Session");
        return "redirect:/login";
    }

    // ================= EDIT PRODUCT =================
    @Override
    public String editProduct(Long id, Model model, HttpSession session) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {

            Product product = productRepository.findById(id).orElseThrow();

            ProductDto dto = new ProductDto();
            dto.setName(product.getName());
            dto.setDescription(product.getDescription());
            dto.setPrice(product.getPrice());
            dto.setStock(product.getStock());
            dto.setCategory(product.getCategory());

            model.addAttribute("productDto", dto);
            model.addAttribute("id", product.getId());
            model.addAttribute("link", product.getImageUrl());

            return "edit-product";
        }

        session.setAttribute("fail", "Invalid Session");
        return "redirect:/login";
    }

    // ================= UPDATE PRODUCT =================
    @Override
    public String updateProduct(Long id, ProductDto productDto, BindingResult result,
                               Model model, HttpSession session) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {

            Product product = productRepository.findById(id).orElseThrow();

            if (result.hasErrors()) {
                model.addAttribute("id", id);
                model.addAttribute("link", product.getImageUrl());
                return "edit-product";
            }

            product.setName(productDto.getName());
            product.setDescription(productDto.getDescription());
            product.setStock(productDto.getStock());
            product.setPrice(productDto.getPrice());
            product.setCategory(productDto.getCategory());

            try {
                if (productDto.getImage() != null &&
                    productDto.getImage().getInputStream().available() > 0) {

                    product.setImageUrl(cloudinaryHelper.saveImage(productDto.getImage()));
                }
            } catch (IOException e) {
                e.printStackTrace();
            }

            productRepository.save(product);

            session.setAttribute("pass", "Product Updated Successfully");
            return "redirect:/merchant/manage-products";
        }

        session.setAttribute("fail", "Invalid Session");
        return "redirect:/login";
    }

    // ================= DELETE =================
    @Override
    public String deleteById(Long id, HttpSession session) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {
            productRepository.deleteById(id);
            session.setAttribute("pass", "Product Deleted Successfully");
            return "redirect:/merchant/manage-products";
        }

        session.setAttribute("fail", "Invalid Session");
        return "redirect:/login";
    }

    // ================= PROFILE =================
    @Override
    public String manageProfile(HttpSession session, Model model) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {
            model.addAttribute("name", merchant.getName());
            return "merchant-manage-profile";
        }

        session.setAttribute("fail", "Invalid Session");
        return "redirect:/login";
    }

    @Override
    public String manageProfile(HttpSession session, UserDto dto) {

        Merchant merchant = (Merchant) session.getAttribute("merchant");

        if (merchant != null) {

            merchant.setName(dto.getName());

            if (dto.getPassword() != null && dto.getPassword().length() > 0) {
                merchant.setPassword(AES.encrypt(dto.getPassword()));
            }

            merchantRepository.save(merchant);

            session.setAttribute("pass", "Profile Updated Successfully");
            return "redirect:/merchant/home";
        }

        session.setAttribute("fail", "Invalid Session");
        return "redirect:/login";
    }
}