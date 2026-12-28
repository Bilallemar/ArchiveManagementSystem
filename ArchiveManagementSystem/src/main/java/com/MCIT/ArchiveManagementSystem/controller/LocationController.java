package com.MCIT.ArchiveManagementSystem.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.MCIT.ArchiveManagementSystem.models.District;
import com.MCIT.ArchiveManagementSystem.models.Province;
import com.MCIT.ArchiveManagementSystem.repositories.DistrictRepository;
import com.MCIT.ArchiveManagementSystem.repositories.ProvinceRepository;
import com.MCIT.ArchiveManagementSystem.services.DistrictService;
import com.MCIT.ArchiveManagementSystem.services.ProvinceService;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final ProvinceRepository provinceRepository;
    private final DistrictRepository districtRepository;
    private final ProvinceService provinceService;
    private final DistrictService districtService;

    public LocationController(ProvinceRepository provinceRepository,
            DistrictRepository districtRepository,
            ProvinceService provinceService,
            DistrictService districtService) {
        this.provinceRepository = provinceRepository;
        this.districtRepository = districtRepository;
        this.provinceService = provinceService;
        this.districtService = districtService;
    }

    // ── Provinces ──

    @GetMapping("/provinces")
    public List<Province> getProvinces() {
        return provinceRepository.findAll();
    }

    @PostMapping("/provinces")
    public Province createProvince(@RequestBody Province province) {
        return provinceService.create(province);
    }

    @PutMapping("/provinces/{id}")
    public Province updateProvince(@PathVariable Integer id, @RequestBody Province province) {
        return provinceService.update(id, province);
    }

    @DeleteMapping("/provinces/{id}")
    public void deleteProvince(@PathVariable Integer id) {
        provinceService.delete(id);
    }

    // ── Districts ──

    @GetMapping("/districts/{provinceId}")
    public List<District> getDistricts(@PathVariable Integer provinceId) {
        return districtRepository.findByProvinceId(provinceId);
    }

    @PostMapping("/provinces/{provinceId}/districts")
    public District createDistrict(@PathVariable Integer provinceId, @RequestBody District district) {
        return districtService.create(provinceId, district);
    }

    @PutMapping("/districts/{id}")
    public District updateDistrict(@PathVariable Integer id, @RequestBody District district) {
        return districtService.update(id, district);
    }

    @DeleteMapping("/districts/{id}")
    public void deleteDistrict(@PathVariable Integer id) {
        districtService.delete(id);
    }
}