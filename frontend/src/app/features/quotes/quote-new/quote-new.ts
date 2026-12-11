import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import {
  AbstractControl,
  FormControl,
  FormControlStatus,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router } from '@angular/router';
import { Observable, Subscription } from 'rxjs';

import {
  ApiError,
  CatalogItem,
  CustomerResponse,
  DocumentType,
  Plan,
  QuoteCalculation,
  QuoteInput,
  UsageTypeOption,
  Valuation,
  VehicleTypeCode,
  VehicleTypeOption,
} from '../../../core/api/api.models';
import { CatalogApi } from '../../../core/api/catalog.api';
import { CustomerApi } from '../../../core/api/customer.api';
import { QuoteApi } from '../../../core/api/quote.api';
import { isHandledGlobally } from '../../../core/errors/api-error';
import { Alert } from '../../../shared/components/alert/alert';
import { CustomerData } from '../../../shared/components/quote-summary/customer-data';
import { QuoteBreakdown } from '../../../shared/components/quote-summary/quote-breakdown';
import { AmountInputDirective } from '../../../shared/forms/amount-input.directive';
import {
  SNACKBAR_ACTION,
  SNACKBAR_DURATION_MS,
  UNDERAGE_MESSAGE,
  quoteSavedMessage,
  valuationRangeMessage,
} from '../../../shared/labels';
import { formatThousands } from '../../../shared/pipes/ars.pipe';
import { documentValidator } from '../../../shared/validators/document.validator';
import { fieldErrorMessage } from '../../../shared/validators/field-error';
import { plateValidator } from '../../../shared/validators/plate.validator';
import { rangeValidator } from '../../../shared/validators/range.validator';

type QuoteForm = QuoteNew['form'];
type ControlName = keyof QuoteForm['controls'];

/**
 * Nueva cotización (04-frontend §4.2, manual 5.2). Un único formulario reactivo con tres bloques.
 * Los controles se llaman como los campos de `QuoteInput`, así cada `fields[i]` de un
 * `VALIDATION_ERROR` se asigna a su control; marca y modelo son controles auxiliares.
 */
@Component({
  selector: 'app-quote-new',
  imports: [
    ReactiveFormsModule,
    MatButton,
    MatCardModule,
    MatFormFieldModule,
    MatInput,
    MatSelectModule,
    Alert,
    AmountInputDirective,
    CustomerData,
    QuoteBreakdown,
  ],
  templateUrl: './quote-new.html',
  styleUrl: './quote-new.scss',
})
export class QuoteNew {
  private readonly customerApi = inject(CustomerApi);
  private readonly catalogApi = inject(CatalogApi);
  private readonly quoteApi = inject(QuoteApi);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  readonly form = new FormGroup({
    // Bloque 1 — Cliente
    documentType: new FormControl<DocumentType | null>(null, Validators.required),
    documentNumber: new FormControl('', { nonNullable: true, validators: Validators.required }),
    // Bloque 2 — Vehículo (brandId y modelId son auxiliares: no van en el QuoteInput)
    vehicleType: new FormControl<VehicleTypeCode | null>(
      { value: null, disabled: true },
      Validators.required,
    ),
    year: new FormControl<number | null>({ value: null, disabled: true }, Validators.required),
    brandId: new FormControl<number | null>({ value: null, disabled: true }, Validators.required),
    modelId: new FormControl<number | null>({ value: null, disabled: true }, Validators.required),
    versionId: new FormControl<number | null>({ value: null, disabled: true }, Validators.required),
    usageType: new FormControl<string | null>({ value: null, disabled: true }, Validators.required),
    plate: new FormControl(
      { value: '', disabled: true },
      { nonNullable: true, validators: [Validators.required, plateValidator] },
    ),
    // Bloque 3 — Plan y suma asegurada
    planCode: new FormControl<string | null>({ value: null, disabled: true }, Validators.required),
    insuredAmount: new FormControl<number | null>(
      { value: null, disabled: true },
      Validators.required,
    ),
  });

  // Opciones de los desplegables
  protected readonly vehicleTypes = signal<VehicleTypeOption[]>([]);
  protected readonly years = signal<number[]>([]);
  protected readonly brands = signal<CatalogItem[]>([]);
  protected readonly models = signal<CatalogItem[]>([]);
  protected readonly versions = signal<CatalogItem[]>([]);
  protected readonly usageTypes = signal<UsageTypeOption[]>([]);
  protected readonly plans = signal<Plan[]>([]);

  // Estado de la pantalla
  private readonly formStatus = signal<FormControlStatus>(this.form.status);
  protected readonly customer = signal<CustomerResponse | null>(null);
  protected readonly customerError = signal<string | null>(null);
  protected readonly searching = signal(false);
  protected readonly valuation = signal<Valuation | null>(null);
  protected readonly valuationError = signal<string | null>(null);
  protected readonly selectedPlanCode = signal<string | null>(null);
  protected readonly result = signal<QuoteCalculation | null>(null);
  protected readonly businessError = signal<string | null>(null);
  protected readonly calculating = signal(false);
  protected readonly saving = signal(false);

  /** Persona física menor de 18 años (C5, P9). */
  protected readonly underage = computed(() => {
    const customer = this.customer();
    return customer?.customerType === 'PERSON' && customer.age !== null && customer.age < 18;
  });
  /** Hay un cliente encontrado y apto: habilita los bloques 2 y 3. */
  protected readonly customerOk = computed(() => this.customer() !== null && !this.underage());
  protected readonly canQuote = computed(
    () =>
      this.formStatus() === 'VALID' &&
      this.customerOk() &&
      this.valuation() !== null &&
      !this.calculating() &&
      !this.saving(),
  );
  protected readonly rangeHint = computed(() => {
    const valuation = this.valuation();
    return valuation
      ? valuationRangeMessage(
          formatThousands(valuation.minAmount),
          formatThousands(valuation.maxAmount),
        )
      : null;
  });
  protected readonly selectedPlanName = computed(
    () => this.plans().find((plan) => plan.code === this.selectedPlanCode())?.name ?? '',
  );
  protected readonly underageMessage = UNDERAGE_MESSAGE;

  /** Entrada del último Cotizar con resultado: Guardar manda exactamente la misma (D9). */
  private lastInput: QuoteInput | null = null;
  private readonly requests = new Map<string, Subscription>();

  constructor() {
    const c = this.form.controls;
    c.documentNumber.addValidators(documentValidator(c.documentType));

    this.request('vehicleTypes', this.catalogApi.vehicleTypes(), (v) => this.vehicleTypes.set(v));
    this.request('years', this.catalogApi.years(), (v) => this.years.set(v));
    this.request('plans', this.catalogApi.plans(), (v) => this.plans.set(v));

    c.documentType.valueChanges.subscribe(() => {
      c.documentNumber.updateValueAndValidity({ emitEvent: false });
      this.clearCustomer();
    });
    c.documentNumber.valueChanges.subscribe(() => this.clearCustomer());
    c.vehicleType.valueChanges.subscribe(() => this.onVehicleTypeChange());
    c.year.valueChanges.subscribe(() => this.onYearChange());
    c.brandId.valueChanges.subscribe(() => this.onBrandChange());
    c.modelId.valueChanges.subscribe(() => this.onModelChange());
    c.versionId.valueChanges.subscribe(() => this.onVersionChange());
    c.planCode.valueChanges.subscribe((code) => this.selectedPlanCode.set(code));
    c.plate.valueChanges.subscribe((plate) => {
      const upper = plate.toUpperCase();
      if (upper !== plate) {
        c.plate.setValue(upper, { emitEvent: false });
      }
    });

    // Cualquier cambio borra el resultado: Guardar desaparece y hay que volver a cotizar (Q1).
    this.form.valueChanges.subscribe(() => this.clearResult());
    this.form.statusChanges.subscribe((status) => this.formStatus.set(status));

    inject(DestroyRef).onDestroy(() => this.requests.forEach((sub) => sub.unsubscribe()));
  }

  protected errorOf(name: ControlName): string | null {
    return fieldErrorMessage(this.form.controls[name].errors);
  }

  // ---- Bloque 1 — Cliente ----

  protected onDocumentEnter(event: Event): void {
    event.preventDefault();
    this.search();
  }

  search(): void {
    const { documentType, documentNumber } = this.form.controls;
    documentType.markAsTouched();
    documentNumber.markAsTouched();
    if (documentType.invalid || documentNumber.invalid || !documentType.value) {
      return; // el formato inválido se ve en el campo y no se llama a la API (P16)
    }
    this.clearCustomer();
    this.clearResult(); // buscar de nuevo invalida el resultado aunque no haya cambiado ningún campo
    this.searching.set(true);
    this.request(
      'customer',
      this.customerApi.find(documentType.value, documentNumber.value),
      (customer) => {
        this.searching.set(false);
        this.customer.set(customer);
        this.syncEnabled();
      },
      (error) => {
        this.searching.set(false);
        this.showError(error, (message) => this.customerError.set(message));
      },
    );
  }

  /** Borra el resultado y el error de negocio: Guardar desaparece y hay que volver a cotizar (Q1). */
  private clearResult(): void {
    this.cancel('calculate');
    this.calculating.set(false);
    this.result.set(null);
    this.lastInput = null;
    this.businessError.set(null);
  }

  private clearCustomer(): void {
    this.cancel('customer');
    this.searching.set(false);
    this.customer.set(null);
    this.customerError.set(null);
    this.syncEnabled();
  }

  // ---- Bloque 2 — Vehículo: cascada (V4, 04-frontend §4.2) ----

  private onVehicleTypeChange(): void {
    this.clearFrom(['brandId', 'modelId', 'versionId', 'usageType', 'insuredAmount']);
    const { vehicleType, year } = this.form.controls;
    if (vehicleType.value) {
      this.request('usageTypes', this.catalogApi.usageTypes(vehicleType.value), (v) =>
        this.usageTypes.set(v),
      );
      if (year.value !== null) {
        this.request('brands', this.catalogApi.brands(vehicleType.value, year.value), (v) =>
          this.brands.set(v),
        );
      }
    }
    this.syncEnabled();
  }

  private onYearChange(): void {
    this.clearFrom(['brandId', 'modelId', 'versionId', 'insuredAmount']);
    const { vehicleType, year } = this.form.controls;
    if (vehicleType.value && year.value !== null) {
      this.request('brands', this.catalogApi.brands(vehicleType.value, year.value), (v) =>
        this.brands.set(v),
      );
    }
    this.syncEnabled();
  }

  private onBrandChange(): void {
    this.clearFrom(['modelId', 'versionId', 'insuredAmount']);
    const { vehicleType, year, brandId } = this.form.controls;
    if (vehicleType.value && year.value !== null && brandId.value !== null) {
      this.request(
        'models',
        this.catalogApi.models(vehicleType.value, year.value, brandId.value),
        (v) => this.models.set(v),
      );
    }
    this.syncEnabled();
  }

  private onModelChange(): void {
    this.clearFrom(['versionId', 'insuredAmount']);
    const { modelId } = this.form.controls;
    if (modelId.value !== null) {
      this.request('versions', this.catalogApi.versions(modelId.value), (v) =>
        this.versions.set(v),
      );
    }
    this.syncEnabled();
  }

  private onVersionChange(): void {
    this.clearFrom(['insuredAmount']);
    const { versionId, year } = this.form.controls;
    if (versionId.value !== null && year.value !== null) {
      this.loadValuation(versionId.value, year.value);
    }
    this.syncEnabled();
  }

  /**
   * Vacía los controles indicados (sin emitir eventos, para no disparar otra cascada) y
   * descarta sus opciones y las peticiones en curso que los cargaban.
   */
  private clearFrom(names: ControlName[]): void {
    const optionsByControl: Partial<Record<ControlName, () => void>> = {
      brandId: () => this.brands.set([]),
      modelId: () => this.models.set([]),
      versionId: () => this.versions.set([]),
      usageType: () => this.usageTypes.set([]),
      insuredAmount: () => this.clearValuation(),
    };
    const requestByControl: Partial<Record<ControlName, string>> = {
      brandId: 'brands',
      modelId: 'models',
      versionId: 'versions',
      usageType: 'usageTypes',
      insuredAmount: 'valuation',
    };
    for (const name of names) {
      const request = requestByControl[name];
      if (request) {
        this.cancel(request);
      }
      optionsByControl[name]?.();
      (this.form.controls[name] as AbstractControl).reset(null, { emitEvent: false });
    }
  }

  // ---- Bloque 3 — Plan y suma asegurada ----

  private loadValuation(versionId: number, year: number): void {
    this.request(
      'valuation',
      this.catalogApi.valuation(versionId, year),
      (valuation) => {
        const { insuredAmount } = this.form.controls;
        this.valuation.set(valuation);
        insuredAmount.setValidators([
          Validators.required,
          rangeValidator(valuation.minAmount, valuation.maxAmount),
        ]);
        this.syncEnabled();
        insuredAmount.setValue(valuation.suggestedAmount);
      },
      (error) => {
        this.showError(error, (message) => this.valuationError.set(message));
        this.syncEnabled();
      },
    );
  }

  private clearValuation(): void {
    this.valuation.set(null);
    this.valuationError.set(null);
    this.form.controls.insuredAmount.setValidators(Validators.required);
  }

  // ---- Habilitación de los campos ----

  /**
   * Bloques 2 y 3: deshabilitados sin cliente apto. Cada campo, además, hasta tener los datos
   * que necesita para cargar sus opciones; la suma asegurada, hasta tener la valuación.
   */
  private syncEnabled(): void {
    const c = this.form.controls;
    const ok = this.customerOk();
    const value = this.form.getRawValue();
    this.setEnabled(c.vehicleType, ok);
    this.setEnabled(c.year, ok);
    this.setEnabled(c.brandId, ok && value.vehicleType !== null && value.year !== null);
    this.setEnabled(c.modelId, ok && value.brandId !== null);
    this.setEnabled(c.versionId, ok && value.modelId !== null);
    this.setEnabled(c.usageType, ok && value.vehicleType !== null);
    this.setEnabled(c.plate, ok);
    this.setEnabled(c.planCode, ok);
    this.setEnabled(c.insuredAmount, ok && this.valuation() !== null);
    this.formStatus.set(this.form.status);
  }

  private setEnabled(control: AbstractControl, enabled: boolean): void {
    if (enabled && control.disabled) {
      control.enable({ emitEvent: false });
    } else if (!enabled && control.enabled) {
      control.disable({ emitEvent: false });
    }
  }

  // ---- Cotizar y Guardar ----

  calculate(): void {
    if (!this.canQuote()) {
      return;
    }
    const input = this.buildInput();
    this.businessError.set(null);
    this.calculating.set(true);
    this.request(
      'calculate',
      this.quoteApi.calculate(input),
      (result) => {
        this.calculating.set(false);
        this.lastInput = input;
        this.result.set(result);
      },
      (error) => {
        this.calculating.set(false);
        this.showError(error, (message) => this.businessError.set(message));
      },
    );
  }

  save(): void {
    const input = this.lastInput;
    if (!input || !this.result() || this.saving()) {
      return;
    }
    this.businessError.set(null);
    this.saving.set(true);
    this.request(
      'save',
      this.quoteApi.save(input),
      (quote) => {
        this.saving.set(false);
        this.snackBar.open(quoteSavedMessage(quote.number), SNACKBAR_ACTION, {
          duration: SNACKBAR_DURATION_MS,
        });
        void this.router.navigate(['/quotes', quote.number]);
      },
      (error) => {
        this.saving.set(false);
        this.showError(error, (message) => this.businessError.set(message));
      },
    );
  }

  private buildInput(): QuoteInput {
    const v = this.form.getRawValue();
    return {
      documentType: v.documentType!,
      documentNumber: v.documentNumber,
      vehicleType: v.vehicleType!,
      year: v.year!,
      versionId: v.versionId!,
      usageType: v.usageType!,
      plate: v.plate,
      planCode: v.planCode!,
      insuredAmount: v.insuredAmount!,
    };
  }

  // ---- Errores (04-frontend §6) ----

  /**
   * `VALIDATION_ERROR`: cada `fields[i]` va a su control (`{ api: message }` y touched).
   * Otro error de negocio: su `message` va a `show` (un `app-alert`).
   * 500, red y sesión vencida ya los resolvió el `errorInterceptor`.
   */
  private showError(error: ApiError, show: (message: string) => void): void {
    if (isHandledGlobally(error)) {
      return;
    }
    if (error.fields.length === 0) {
      show(error.message);
      return;
    }
    const unassigned: string[] = [];
    for (const field of error.fields) {
      const control = this.form.get(field.field);
      if (control) {
        control.setErrors({ api: field.message });
        control.markAsTouched();
      } else {
        unassigned.push(field.message);
      }
    }
    if (unassigned.length > 0) {
      show(unassigned.join(' · '));
    }
    this.formStatus.set(this.form.status);
  }

  // ---- Peticiones ----

  /** Hace la petición y cancela la anterior con la misma clave (evita respuestas desordenadas). */
  private request<T>(
    key: string,
    source: Observable<T>,
    next: (value: T) => void,
    error?: (error: ApiError) => void,
  ): void {
    this.cancel(key);
    this.requests.set(
      key,
      source.subscribe({
        next,
        error: (e: ApiError) => error?.(e),
      }),
    );
  }

  private cancel(key: string): void {
    this.requests.get(key)?.unsubscribe();
    this.requests.delete(key);
  }
}
