"""
train_and_export.py
--------------------
Trains a simple XGBoost classifier on the Iris dataset
and exports it to ONNX format for the Java serving engine.

Requirements:
    pip install scikit-learn xgboost onnxmltools skl2onnx numpy
"""

import numpy as np
from sklearn.datasets import load_iris
from sklearn.model_selection import train_test_split
from sklearn.preprocessing import StandardScaler
from sklearn.pipeline import Pipeline
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import classification_report
from skl2onnx import convert_sklearn
from skl2onnx.common.data_types import FloatTensorType
import os

def train_and_export():
    print("Loading Iris dataset...")
    iris = load_iris()
    X, y = iris.data.astype(np.float32), iris.target

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )

    print("Training Logistic Regression pipeline...")
    pipeline = Pipeline([
        ("scaler", StandardScaler()),
        ("clf", LogisticRegression(max_iter=1000, random_state=42))
    ])
    pipeline.fit(X_train, y_train)

    y_pred = pipeline.predict(X_test)
    print("\nClassification Report:")
    print(classification_report(y_test, y_pred, target_names=iris.target_names))

    print("\nExporting to ONNX...")
    initial_type = [("float_input", FloatTensorType([None, X.shape[1]]))]
    onnx_model = convert_sklearn(pipeline, initial_types=initial_type)

    os.makedirs("models", exist_ok=True)
    output_path = "models/model.onnx"
    with open(output_path, "wb") as f:
        f.write(onnx_model.SerializeToString())

    print(f"Model exported to: {output_path}")
    print(f"Input shape: [batch_size, {X.shape[1]}]")
    print(f"Classes: {list(iris.target_names)}")
    print("\nDone! You can now run the Java serving engine.")

if __name__ == "__main__":
    train_and_export()
