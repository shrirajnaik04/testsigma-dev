import {Component, OnInit} from "@angular/core";
import {ChromeRecorderService} from "../../services/chrome-recoder.service";
import {MatDialog} from "@angular/material/dialog";
import {FirstChromeInstallComponent} from "./first-chrome-install.component";

@Component({
  selector: 'app-chrome-record-button',
  template: `
    <button
      *ngIf="chromeRecorderService?.isChrome"
      (click)="chromeRecorderService?.isStepRecorder? stopRecoding() : openRecorderPopup()"
      class="theme-btn-clear-default nlp-record-default-button ml-14 position-relative py-6 text-nowrap">
      <span class="recorder-beta-btn" [translate]="'message.common.beta_tag'"></span>
      <div
        class="rounded-circle btn mr-5 p-4 my-2"
        [class.result-status-1]="chromeRecorderService?.isStepRecorder"
        [class.result-status-0]="!chromeRecorderService?.isStepRecorder"></div>
      <span
        [translate]="(!chromeRecorderService?.isStepRecorder)?'btn.common.record':'message.common.stop'"></span>
    </button>
    <div class="d-none nlp-record-button">
      <button
        *ngIf="chromeRecorderService?.isChrome"
        (click)="chromeRecorderService?.isStepRecorder? stopRecoding() : openRecorderPopup()"
        class="theme-btn-primary ml-14 position-relative py-8 text-nowrap border-rds-26 pl-15">
        <span
          [translate]="(!chromeRecorderService?.isStepRecorder)?'btn.common.start_record':'message.common.stop'"></span>
        <i class="fa-arrow-right text-white pl-15"></i>
      </button>
    </div>
  `,
  styles: [
  ]
})
export class ChromeRecordButtonComponent implements OnInit {

  constructor(
    public chromeRecorderService: ChromeRecorderService,
    private matModal: MatDialog) { }

  ngOnInit(): void {
  }

  stopRecoding() {
    console.log('[ChromeRecorder] Stop button clicked, calling stopSpying with isStep=true');
    this.chromeRecorderService.stopSpying(true);
    this.chromeRecorderService.isStepRecorder = false;
    // Workaround: Force page reload after stopping recording to show recorded steps
    console.log('[ChromeRecorder] Scheduling page reload after stop');
    setTimeout(() => {
      console.log('[ChromeRecorder] Executing page reload');
      window.location.href = window.location.href;
    }, 1500);
  }

  openRecorderPopup() {
    // For local development, bypass the install check and allow recording
    // The legacy extension should work with localhost if loaded as unpacked
    const isLocalDev = window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1';
    
    if(this.chromeRecorderService.isInstalled || isLocalDev) {
      console.log('[ChromeRecorder] Extension detected or local dev mode, getting step list');
      if (!this.chromeRecorderService.isInstalled && isLocalDev) {
        console.warn('[ChromeRecorder] Running in local dev mode - extension ping not received, proceeding anyway');
        console.warn('[ChromeRecorder] Make sure the extension is loaded and refresh the page');
      }
      this.chromeRecorderService.getStepList();
    } else {
      console.log('[ChromeRecorder] Extension not installed, showing install dialog');
      this.openFirstInstallChrome()
    }
  }

  openFirstInstallChrome() {
    this.matModal.open(FirstChromeInstallComponent, {
      width: '512px',
      position: {left: '80px', bottom:'60px'},
      panelClass: ['mat-overlay', 'onboarding-help-container'],
      disableClose: true
    });
  }

  private startRecording() {
    this.chromeRecorderService.isStepRecorder = true;
    this.chromeRecorderService.startRecording()
  }

}
